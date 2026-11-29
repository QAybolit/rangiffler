package io.student.rangiffler.network;

import tools.jackson.databind.json.JsonMapper;

/**
 * The one Jackson mapper of the network package, so every class reads and builds JSON the same way.
 */
final class GqlJson {

    static final JsonMapper MAPPER = JsonMapper.builder().build();

    private GqlJson() {
    }
}
