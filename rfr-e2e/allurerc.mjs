import { existsSync, readFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const results = process.env.ALLURE_RESULTS_DIR ?? resolve(here, "build/allure-results");
const file = join(results, "environment.properties");

const variables = existsSync(file)
    ? Object.fromEntries(
          readFileSync(file, "utf8")
              .split("\n")
              .filter((line) => line.includes("="))
              .map((line) => {
                  const at = line.indexOf("=");
                  return [line.slice(0, at), line.slice(at + 1)];
              }),
      )
    : {};

const failures = ["failed", "broken"];
const resolutionLinks = {
    github: {
        nameTemplate: "GitHub issue #%s",
        urlTemplate: "https://github.com/QAybolit/rangiffler/issues/%s",
    },
};
const networkError = /\b(?:ERR_(?:CONNECTION_(?:REFUSED|RESET|CLOSED|TIMED_OUT)|ADDRESS_UNREACHABLE|NAME_NOT_RESOLVED|INTERNET_DISCONNECTED|TIMED_OUT)|ECONN(?:REFUSED|RESET)|ETIMEDOUT|ENOTFOUND)\b/;

export default {
    name: "Rangiffler E2E",
    resultsDir: results,
    historyPath: resolve(here, ".allure/history.jsonl"),
    historyLimit: 10,
    resolutions: {
        knownIssuesPath: resolve(here, "build/known-issues.json"),
        links: resolutionLinks,
        rules: [
            {
                resolution: "issue",
                issue: { id: "9", type: "github" },
                testCaseId: [
                    "[engine:junit-jupiter]/[class:io.student.rangiffler.test.travels.PhotoDeletionTest]/[method:shouldDeletePhoto(io.student.rangiffler.data.TestUser)]",
                ],
                messageRegexp: String.raw`The feed lists a photo that must be absent: \[Амстердам!\]`,
            },
        ],
    },
    categories: {
        rules: [
            {
                name: "visual",
                matchers: {
                    statuses: failures,
                    trace: /\bio\.student\.rangiffler\.visual\.ScreenshotMismatchError\b/,
                },
            },
            {
                name: "stand",
                matchers: [
                    { statuses: failures, message: /^The stand is not ready after \d+ s\b/ },
                    { statuses: failures, message: networkError },
                    { statuses: failures, trace: networkError },
                    {
                        statuses: failures,
                        trace: /\b(?:java\.net\.(?:ConnectException|UnknownHostException|NoRouteToHostException|SocketTimeoutException)|java\.net\.http\.Http(?:Connect)?TimeoutException|com\.mysql\.(?:cj\.jdbc\.)?exceptions\.CommunicationsException)\b/,
                    },
                ],
            },
            {
                name: "data",
                matchers: {
                    statuses: ["broken"],
                    trace: /BadSqlGrammarException|SQLSyntaxErrorException|DataIntegrityViolationException/,
                },
            },
        ],
    },
    variables,
    environments: {
        local: {
            name: "Local stand",
            matcher: () => true,
            variables,
        },
    },
    plugins: {
        awesome: {
            options: {
                singleFile: false,
            },
        },
        failures: {
            import: fileURLToPath(new URL("./failures-plugin.mjs", import.meta.url)),
            options: { resultsDir: results, resolutionLinks },
        },
    },
};
