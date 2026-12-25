rootProject.name = "locklogin-neo"
include("neo-api")
include("neo-common")
include("neo-api-bridge")
include("neo-essentials")
include("neo-essentials:jooq")
include("neo-essentials:crypto")
include("neo-essentials:auth")
include("neo-bases")
include("neo-bases:bukkit")
include("neo-plugins")
include("neo-plugins:spigot")
include("neo-plugins:spigot-loader")
include("neo-common:bootstrap")
include("neo-api:bukkit")
include("neo-common:bukkit")

// For now this will be disabled
//include("neo-protocol")