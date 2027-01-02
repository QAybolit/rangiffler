import { createHash } from "node:crypto";
import { mkdir, readFile, realpath, stat, writeFile } from "node:fs/promises";
import { createRequire } from "node:module";
import { basename, dirname, isAbsolute, join, relative, resolve, sep } from "node:path";
import { pathToFileURL } from "node:url";

const errorLimit = 200;

function statusLabel(status) {
    return status === "broken"
        ? '🟡 **<span style="color: #d29922">broken</span>**'
        : '🔴 **<span style="color: #d73a49">failed</span>**';
}

function markdown(text) {
    return text.replace(/\s+/g, " ").trim().replace(/[\\`*_\[\]<>]/g, "\\$&");
}

function describeError(error) {
    const trace = error?.trace?.trim().split(/\r\n?|\n/, 1)[0] ?? "";
    const type = trace.match(/^[\w.$]+(?=:|$)/)?.[0] ?? "";
    const message = error?.message?.trim() || trace;
    const [line] = message.split(/\r\n?|\n/, 1);
    const [summary] = (line || "No error message").split(" ==> expected:", 1);
    const characters = [...summary];
    return {
        key: JSON.stringify([type, message]),
        summary: markdown(characters.length > errorLimit
            ? characters.slice(0, errorLimit - 1).join("").trimEnd() + "…"
            : summary),
    };
}

async function inputDirectories(entry, resultsDir) {
    const args = process.argv.slice(2);
    if (!["generate", "open", "serve"].includes(args[0])) {
        return [resultsDir];
    }

    // Use the same parser and directory resolution as the installed Allure CLI.
    const cli = createRequire(entry);
    const modules = dirname(cli.resolve("allure"));
    const manifest = cli.resolve("clipanion/package.json");
    const clipanion = JSON.parse(await readFile(manifest, "utf8"));
    const { Cli } = await import(pathToFileURL(resolve(dirname(manifest), clipanion.exports["."].import)).href);
    const { GenerateCommand, OpenCommand } = await import(
        pathToFileURL(join(modules, "commands/index.js")).href
    );
    const { resolveAndFindResultsDirs } = await import(
        pathToFileURL(join(modules, "utils/resultsPatterns.js")).href
    );
    const command = Cli.from([GenerateCommand, OpenCommand]).process(args);
    const { resultDirectories } = await resolveAndFindResultsDirs(
        command.cwd ?? process.cwd(), command.resultsDir, resultsDir
    );
    return resultDirectories;
}

async function resultSource(test, directories) {
    const file = test.sourceMetadata?.metadata?.originalFileName;
    if (typeof file !== "string" || basename(file) !== file || !file.endsWith("-result.json")) {
        return undefined;
    }

    const candidates = [];
    for (const directory of directories) {
        const source = join(directory, file);
        try {
            if ((await stat(source)).isFile()) {
                candidates.push(source);
            }
        } catch (error) {
            if (error.code !== "ENOENT" && error.code !== "ENOTDIR") {
                throw error;
            }
        }
    }
    if (candidates.length <= 1) {
        return candidates[0];
    }

    // A result file name can repeat across input directories, so match the ID used by the Allure store.
    const matches = [];
    for (const source of candidates) {
        let raw;
        try {
            raw = JSON.parse(await readFile(source, "utf8"));
        } catch (error) {
            if (error instanceof SyntaxError || error.code === "ENOENT") {
                continue;
            }
            throw error;
        }
        if (typeof raw?.uuid === "string" && createHash("md5").update(raw.uuid).digest("hex") === test.id) {
            matches.push(source);
        }
    }
    return matches.length === 1 ? matches[0] : undefined;
}

async function sourceLink(test, directories, reportDir) {
    const source = await resultSource(test, directories);
    if (!source) {
        return "source JSON unavailable";
    }
    const path = relative(reportDir, source);
    const target = isAbsolute(path)
        ? pathToFileURL(source).href
        : path.split(sep).map(encodeURIComponent).join("/");
    return `[JSON](<${target}>)`;
}

async function knownIssues(tests, store, links, directories, reportDir) {
    const groups = new Map();
    for (const test of tests) {
        const issue = await store.resolutionIssueByTestResultId(test.id);
        const template = issue && links?.[issue.type];
        const label = template?.urlTemplate
            ? `[${markdown((template.nameTemplate ?? "Issue #%s").replace("%s", issue.id))}](<${template.urlTemplate.replace("%s", encodeURIComponent(issue.id))}>)`
            : markdown(test.resolution);
        if (!groups.has(label)) {
            groups.set(label, []);
        }
        groups.get(label).push(
            `- ${statusLabel(test.status)} ${markdown(test.fullName || test.name)} · ${await sourceLink(test, directories, reportDir)}`
        );
    }
    return tests.length === 0 ? [] : [
        `## Известные проблемы (${tests.length})`,
        ...[...groups].sort(([a], [b]) => a.localeCompare(b)).map(([label, lines]) =>
            [`### ${label} (${lines.length})`, "", ...lines.sort()].join("\n")
        ),
    ];
}

/** Builds a compact index of final failures using the same categorization as the Allure report. */
export default class FailuresPlugin {
    constructor({ resultsDir, resolutionLinks }) {
        this.resultsDir = resolve(resultsDir);
        this.resolutionLinks = resolutionLinks;
    }

    /** Writes links to the original test results alongside the generated report. */
    async done(context, store) {
        const reportDir = resolve(context.output);
        const index = join(reportDir, "failures.md");
        // A second report subdirectory would prevent Allure from flattening the Awesome report.
        await mkdir(reportDir, { recursive: true });
        const failures = await store.allTestResults({
            includeRetries: false,
            filter: ({ status }) => status === "failed" || status === "broken",
        });
        const tests = failures.filter(test => !test.resolution);
        const known = failures.filter(test => test.resolution);
        const heading = [
            "# Failures",
            `**New failures** · ${tests.length}`,
            [
                "| Status | Count |",
                "| :--- | ---: |",
                ...["failed", "broken"].map(status =>
                    `| ${statusLabel(status)} | ${tests.filter(test => test.status === status).length} |`
                ),
            ].join("\n"),
        ];
        if (failures.length === 0) {
            await writeFile(index, [...heading, "No failed or broken tests."].join("\n\n") + "\n", "utf8");
            return;
        }

        // Gradle installs Allure in its build directory, so resolve the API from the running CLI.
        const entry = await realpath(process.argv[1]);
        const cli = createRequire(entry);
        const directories = await inputDirectories(entry, this.resultsDir);
        const { extractErrorMatchingData, matchCategory } = await import(
            pathToFileURL(cli.resolve("@allurereport/core-api")).href
        );
        const categories = context.categories ?? [];
        const entries = new Map(categories.map(({ name }) => [name, new Map()]));
        for (const test of tests) {
            const category = matchCategory(categories, extractErrorMatchingData(test))?.name ?? "Uncategorized";
            if (!entries.has(category)) {
                entries.set(category, new Map());
            }
            const groups = entries.get(category);
            const { key, summary } = describeError(test.error);
            if (!groups.has(key)) {
                groups.set(key, { summary, lines: [] });
            }

            const name = markdown(test.fullName || test.name);
            const link = await sourceLink(test, directories, reportDir);
            groups.get(key).lines.push(`- ${statusLabel(test.status)} ${name} · ${link}`);
        }

        const sections = [...entries]
            .filter(([, groups]) => groups.size > 0)
            .map(([category, groups]) => {
                const errors = [...groups.values()].sort((a, b) => a.summary.localeCompare(b.summary));
                const count = errors.reduce((total, { lines }) => total + lines.length, 0);
                const subsections = errors.map(({ summary, lines }) =>
                    [`### ${summary} (${lines.length})`, "", ...lines.sort()].join("\n")
                );
                return [`## ${markdown(category)} (${count})`, ...subsections].join("\n\n");
            });
        await writeFile(
            index,
            [...heading, ...sections, ...await knownIssues(known, store, this.resolutionLinks, directories, reportDir)]
                .join("\n\n") + "\n",
            "utf8"
        );
    }
}
