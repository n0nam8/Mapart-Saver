plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.8"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    swaps["mod_version"] = "\"${property("mod.version")}\";"
    swaps["minecraft"] = "\"${node.metadata.version}\";"
    swaps["mod_id"] = "\"${property("mod.id")}\";"
    swaps["mod_name"] = "\"${property("mod.name")}\";"
    constants["release"] = property("mod.id") != "template"
    dependencies["fapi"] = node.project.property("fabric_api") as String

    replacements {
        string(current.parsed >= "26.1") {
            replace(".command.v2.ClientCommandManager", ".command.v2.ClientCommands")
        }
    }
}
