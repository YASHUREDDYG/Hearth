package app.hearth.ai

import app.hearth.core.model.AiChatMessage
import app.hearth.core.model.AiRole

/** Resolve only user text. Model replies, history and web results cannot dispatch actions. */
object HearthQuestions {
    data class Action(val command: String, val label: String)

    private val actions = mapOf(
        "/start-server" to "Start the Hearth server",
        "/stop-server" to "Stop the Hearth server and disconnect clients",
        "/backup" to "Create a local database snapshot",
        "/stop-site" to "Stop sharing the website",
        "/start-ssh" to "Start SSH", "/stop-ssh" to "Stop SSH",
        "/start-alpine" to "Start Alpine", "/stop-alpine" to "Stop Alpine",
        "/start-tunnel" to "Start a public tunnel", "/stop-tunnel" to "Stop the tunnel"
    )
    private val reads = setOf("/status", "/services", "/service-status", "/telemetry", "/diagnostics",
        "/database", "/projects", "/db-changes", "/website", "/privileges", "/address", "/snapshots", "/models", "/help")

    private fun clean(input: String) = input.trim().lowercase().trimEnd('.', '?', '!')
        .replace(Regex("""\s+"""), " ")

    fun action(input: String): Action? {
        val text = clean(input).removePrefix("please ").removePrefix("can you ").removePrefix("could you ")
            .removeSuffix(" please").removeSuffix(" chey").removeSuffix(" cheyyi").removeSuffix(" cheyi")
        val key = when {
            text in actions -> text
            text == "start ssh server" -> "/start-ssh"
            text == "stop ssh server" -> "/stop-ssh"
            text in setOf("backup", "backup the database", "backup database", "backup hearth", "back up hearth",
                "create a backup", "take a backup", "create snapshot", "create a snapshot", "take snapshot", "backup teesuko") -> "/backup"
            text in setOf("stop website sharing","stop sharing the website","stop website","stop site","website stop") -> "/stop-site"
            else -> {
                val parts = text.replace(Regex("""\b(the|my|hearth|local)\b"""), "").trim().split(Regex("""\s+"""))
                if (parts.size != 2) return null
                val verb = parts.singleOrNull { it == "start" || it == "stop" } ?: return null
                val target = parts.first { it != verb }
                "/$verb-$target"
            }
        }
        return actions[key]?.let { Action(key, it) }
    }

    fun read(input: String): String? {
        val q = clean(input)
        if (q in reads) return q
        if (q.startsWith("/")) return "/help"
        val words = q.split(Regex("""[^\p{L}0-9]+""")).toSet()
        fun has(vararg choices: String) = choices.any { it in words }
        val hearth = has("hearth","hearthdb")
        // A mention of a device or service in a creative or technical request is not a status query.
        if (has("write","draft","compose","design","build","teach","compare","versus","vs","recommend","choose",
                "suggest","translate","summarize","story","poem","script","history","optimize",
                "improve","learn","better","best","should","would","remember","imagine","pretend",
                "rayi","raayi","nerpinchu") || q.startsWith("help me ")) return null
        val database = has("db","database","hearthdb","collections","collection","documents","records","tables")
        if (has("records","tables","documents") && !has("hearth","hearthdb","db","database","collection","collections") &&
            words.size > 4 && !has("my","our","mana","naa","this")) return null
        val server = has("server","dashboard","servers")
        if (server && (has("avvatledu","avatledu","raavatledu","failed","failing","troubleshoot") ||
                q.contains("not working") || q.contains("not starting") || q.contains("not stopping"))) return "/diagnostics"
        if (q in setOf("what is hearth","hearth ante enti","how does hearth work","hearth ela work avuthundi")) return "/help"
        if (q in setOf("how do i download a model","how to download models","model ela download cheyali")) return "/model-help"
        if (q in setOf("what is a database","what is a server","what is a collection","what is ram","what is an ip address")) return null
        val asking = has("my","mana","naa","na","our","this","phone","device","current","available","now","remaining","left",
            "status","entha","enthi","enti","undi","undhi","unnayi","unnai","chudu","cheppu","show","open","check","list","running","online","offline","enni","total")
        if (has("explain","difference","why","enduku","ela","tutorial","example","code","configure","setup","connect") ||
            (has("how") && !has("many","much","long"))) {
            return when {
                has("connect","setup") && (server || hearth) -> "/connect-help"
                database && (hearth || has("ela","create","add","insert")) -> "/db-help"
                has("backup","snapshot") && (hearth || has("ela","create","take")) -> "/backup-help"
                server && has("start","stop") -> "/server-help"
                else -> null
            }
        }
        if (has("not","isn't","dont","never","without","avoid","delete","remove","reset","restart","disable","enable","start","stop")) return null
        if (has("model","models") && (asking || hearth || has("selected","installed","using","active","which"))) return "/models"
        if (has("projects","project") && (asking || hearth || database)) return "/projects"
        if (database && has("changes","latest","recent","feed")) return "/db-changes"
        if (database && (hearth || asking || has("many","count","size") || words.size == 1)) return "/database"
        if (has("backups","snapshots","backup","snapshot") && (asking || has("latest","last","many") || hearth)) return "/snapshots"
        if (has("ip","url","address","port","link") && (asking || server || hearth || words.size == 1)) return "/address"
        if (has("services","servers","ssh","alpine","tunnel","spaces") && (asking || hearth || words.size == 1)) return "/services"
        if (has("website","site") && (asking || hearth)) return "/website"
        if (has("root","rooted","privileges","permissions","privilege","shizuku") && (asking || hearth || words.size == 1)) return "/privileges"
        if (has("diagnostics","diagnose") || server && has("issues","problem")) return "/diagnostics"
        if (has("battery","ram","storage","memory","temperature","temp","uptime","telemetry","health") &&
            (asking || has("much","long","free","level","percentage","charging") || words.size == 1)) return "/telemetry"
        if ((server || hearth) && (asking || has("up","down","active","on","off","live","working","nadustunda","avuthunda")) || q == "status") return "/status"
        if (q in setOf("help","what can you do","what is hearth","hearth ante enti")) return "/help"
        return null
    }

    private val webIntent = Regex("""\b(search (the )?(web|internet|online)|look up|search for|today.s|today|latest|current events|news|weather|online lo search)\b""")
    private val privateContext = Regex("""\b(my|our|mine|hearth|hearthdb|password|pin|token|secret|key|localhost|mana|naa)\b|@|https?://|\d+\.\d+\.\d+\.\d+""")

    fun needsWeb(input: String): Boolean {
        val q = clean(input)
        return webIntent.containsMatchIn(q) && !privateContext.containsMatchIn(q) &&
            !q.startsWith("/") && read(q) == null && action(q) == null
    }

    fun localContext(prior: List<AiChatMessage>, prompt: String): List<AiChatMessage> {
        // Reserve room for the system message, chat template and generated tokens.
        var remaining = (3000 - prompt.toByteArray().size).coerceIn(0, 2000)
        val turns = mutableListOf<List<AiChatMessage>>()
        for (pair in prior.takeLast(8).chunked(2).asReversed()) {
            if (pair.size != 2 || pair[0].role != AiRole.USER || pair[1].role != AiRole.ASSISTANT) continue
            if (action(pair[0].text) != null) continue
            val turn = pair.map { it.copy(text = it.text.take(650)) }
            remaining -= turn.sumOf { it.text.toByteArray().size }
            if (remaining < 0) break
            turns.add(turn)
        }
        return turns.asReversed().flatten()
    }

    fun destination(input: String): String? = when (action(input)?.command ?: read(input)) {
        "/address", "/connect-help", "/status", "/server-help", "/start-server", "/stop-server" -> "home"
        "/database", "/projects", "/db-help", "/db-changes", "/backup", "/backup-help", "/snapshots" -> "vault"
        "/diagnostics", "/telemetry" -> "pulse"
        "/services", "/service-status", "/start-ssh", "/stop-ssh", "/start-alpine", "/stop-alpine" -> "spaces"
        "/privileges", "/website", "/stop-site" -> "settings"
        else -> null
    }

    fun guide(key: String): String? = when (key) {
        "/help" -> "Hearth hosts a local server and database on your Android phone. Ask for the dashboard address, battery, services, collections, projects, snapshots or AI models. Try “Is my server running?” or “Create a backup”."
        "/connect-help" -> "Start the server on Home. Connect the other device to the same Wi-Fi, open the dashboard address in its browser, then reveal the session PIN on Home and enter it there."
        "/server-help" -> "Go to Home → Admin. Tap Start server, or tap Stop server and confirm. Stopping disconnects dashboard clients."
        "/db-help" -> "Open Home → Hearth DB → Add document. Enter a collection name such as notes and a JSON object like {\"title\":\"First note\"}. Tap Insert, then select notes to check the record."
        "/model-help" -> "Tap the model selector at the top of AI Assistant. Select a model, then tap Download to phone. Files are stored in HEARTH/AI."
        "/backup-help" -> "Open Tools → Vault → Snapshots → Create snapshot. Check the status before relying on the backup."
        else -> null
    }
}
