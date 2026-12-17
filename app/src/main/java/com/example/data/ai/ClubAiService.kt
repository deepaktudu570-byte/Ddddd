package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.ClubDesignConfig
import com.example.data.model.ClubInfo
import com.example.data.model.DesignTypographyStyle
import com.example.data.model.Fixture
import com.example.data.model.FixtureStatus
import com.example.data.model.Game
import com.example.data.model.GameStatus
import com.example.data.model.HomeLayoutStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiDesignProposal(
    val assistantSummary: String,
    val updatedDesign: ClubDesignConfig? = null,
    val updatedClubInfo: ClubInfo? = null,
    val draftAnnouncement: Announcement? = null,
    val draftFixture: Fixture? = null,
    val draftGame: Game? = null
) {
    fun hasAnyChanges(): Boolean =
        updatedDesign != null ||
            updatedClubInfo != null ||
            draftAnnouncement != null ||
            draftFixture != null ||
            draftGame != null
}

class ClubAiService {

    companion object {
        private const val TAG = "ClubAiService"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
    }

    private val aiBackend by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    private val designSchema: Schema by lazy {
        val hexDesc = "6-digit RGB hex color formatted strictly as #RRGGBB"
        val designUpdateSchema = Schema.obj(
            properties = mapOf(
                "primaryColorHex" to Schema.string(description = "Primary accent color ($hexDesc)"),
                "secondaryColorHex" to Schema.string(description = "Secondary club color ($hexDesc)"),
                "accentColorHex" to Schema.string(description = "Highlight badge/gold accent color ($hexDesc)"),
                "darkBackgroundHex" to Schema.string(description = "Dark mode screen background ($hexDesc)"),
                "darkSurfaceHex" to Schema.string(description = "Dark mode card surface ($hexDesc)"),
                "lightBackgroundHex" to Schema.string(description = "Light mode screen background ($hexDesc)"),
                "lightSurfaceHex" to Schema.string(description = "Light mode card surface ($hexDesc)"),
                "themeModeOverride" to Schema.enumeration(
                    values = listOf("AUTO", "DARK", "LIGHT"),
                    description = "AUTO lets members toggle dark/light; DARK forces dark mode; LIGHT forces light mode"
                ),
                "cardCornerRadiusDp" to Schema.integer(description = "Card corner radius in dp between 4 and 32"),
                "cardBorderWidthDp" to Schema.integer(description = "Card outline thickness in dp between 0 and 4"),
                "heroBannerHeightDp" to Schema.integer(description = "Home hero banner height in dp between 160 and 340"),
                "typographyStyle" to Schema.enumeration(
                    values = listOf("ATHLETIC", "MODERN", "TECH_MONO"),
                    description = "Typography mood for headings and UI"
                ),
                "homeLayoutStyle" to Schema.enumeration(
                    values = listOf("GRID", "LIST", "COMPACT"),
                    description = "Home screen command center layout style"
                ),
                "heroBadgeText" to Schema.string(description = "Short pill badge at top-right of home hero (max 40 chars)"),
                "commandCenterTitle" to Schema.string(description = "Section heading above the 4 main cards (max 60 chars)"),
                "membersCardTitle" to Schema.string(description = "Custom label for Members card (max 40 chars)"),
                "gamesCardTitle" to Schema.string(description = "Custom label for All Games card (max 40 chars)"),
                "moneyCardTitle" to Schema.string(description = "Custom label for Money Collection card (max 40 chars)"),
                "fixturesCardTitle" to Schema.string(description = "Custom label for All Fixtures card (max 40 chars)"),
                "showHeroBanner" to Schema.boolean(description = "Show or hide hero banner on Home"),
                "showQuickCards" to Schema.boolean(description = "Show or hide the 4 main cards on Home"),
                "showUpcomingMatch" to Schema.boolean(description = "Show or hide upcoming match spotlight on Home"),
                "showRecentResults" to Schema.boolean(description = "Show or hide recent match results strip on Home"),
                "showAnnouncements" to Schema.boolean(description = "Show or hide announcements section on Home"),
                "showGalleryStrip" to Schema.boolean(description = "Show or hide gallery teaser strip on Home"),
                "designNotes" to Schema.string(description = "Brief note summarizing this design style")
            ),
            optionalProperties = listOf(
                "primaryColorHex", "secondaryColorHex", "accentColorHex",
                "darkBackgroundHex", "darkSurfaceHex", "lightBackgroundHex", "lightSurfaceHex",
                "themeModeOverride", "cardCornerRadiusDp", "cardBorderWidthDp", "heroBannerHeightDp",
                "typographyStyle", "homeLayoutStyle", "heroBadgeText", "commandCenterTitle",
                "membersCardTitle", "gamesCardTitle", "moneyCardTitle", "fixturesCardTitle",
                "showHeroBanner", "showQuickCards", "showUpcomingMatch",
                "showRecentResults", "showAnnouncements", "showGalleryStrip", "designNotes"
            ),
            description = "Optional visual design, color palette, typography, layout, labels, and visibility updates"
        )

        val clubInfoPatchSchema = Schema.obj(
            properties = mapOf(
                "clubName" to Schema.string(description = "Club display name (max 80 chars)"),
                "welcomeMessage" to Schema.string(description = "Home welcome tagline (max 300 chars)"),
                "introduction" to Schema.string(description = "About club introduction"),
                "history" to Schema.string(description = "Club history text"),
                "achievements" to Schema.string(description = "Club achievements summary"),
                "tournaments" to Schema.string(description = "Tournament participation text"),
                "awards" to Schema.string(description = "Awards and trophies text"),
                "rulesAndRegulations" to Schema.string(description = "Numbered club rules and regulations"),
                "visionAndMission" to Schema.string(description = "Club vision and mission statement")
            ),
            optionalProperties = listOf(
                "clubName", "welcomeMessage", "introduction", "history",
                "achievements", "tournaments", "awards", "rulesAndRegulations", "visionAndMission"
            ),
            description = "Optional club branding copy and About Our Club content updates"
        )

        val draftAnnouncementSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Notice headline (max 120 chars)"),
                "body" to Schema.string(description = "Detailed notice text (max 2000 chars)"),
                "category" to Schema.enumeration(listOf("MATCH", "NOTICE", "FINANCE", "GALLERY", "GENERAL")),
                "pinned" to Schema.boolean(description = "Whether notice should be pinned at top")
            ),
            optionalProperties = listOf("pinned"),
            description = "Optional new club announcement to publish"
        )

        val draftFixtureSchema = Schema.obj(
            properties = mapOf(
                "opponent" to Schema.string(description = "Opponent club name"),
                "matchDate" to Schema.string(description = "Match date in YYYY-MM-DD format"),
                "matchTime" to Schema.string(description = "Kickoff time e.g. 16:00"),
                "venue" to Schema.string(description = "Ground or stadium name"),
                "tournament" to Schema.string(description = "Tournament or cup name"),
                "notes" to Schema.string(description = "Optional match notes")
            ),
            optionalProperties = listOf("notes"),
            description = "Optional upcoming fixture to add to the club schedule"
        )

        val draftGameSchema = Schema.obj(
            properties = mapOf(
                "opponent" to Schema.string(description = "Opponent club name"),
                "matchDate" to Schema.string(description = "Match date in YYYY-MM-DD format"),
                "venue" to Schema.string(description = "Ground or stadium name"),
                "tournament" to Schema.string(description = "Tournament or friendly label"),
                "status" to Schema.enumeration(listOf("UPCOMING", "LIVE", "COMPLETED")),
                "homeScore" to Schema.integer(description = "S.D.Y.C Uparsholi score"),
                "awayScore" to Schema.integer(description = "Opponent score"),
                "notes" to Schema.string(description = "Optional match summary or scorers note")
            ),
            optionalProperties = listOf("tournament", "notes"),
            description = "Optional match record to add to All Games"
        )

        Schema.obj(
            properties = mapOf(
                "assistantSummary" to Schema.string(description = "Clear, concise summary for the Club Admin explaining what was designed or drafted"),
                "designUpdate" to designUpdateSchema,
                "clubInfoUpdate" to clubInfoPatchSchema,
                "draftAnnouncement" to draftAnnouncementSchema,
                "draftFixture" to draftFixtureSchema,
                "draftGame" to draftGameSchema
            ),
            optionalProperties = listOf(
                "designUpdate", "clubInfoUpdate", "draftAnnouncement", "draftFixture", "draftGame"
            )
        )
    }

    private fun buildSystemPrompt(currentDesign: ClubDesignConfig, currentInfo: ClubInfo): String = """
        You are the private Admin-only AI Design & Club Architect for the official "${currentInfo.clubName}" football club Android app.
        Only the verified club Admin can talk to you. You help the Admin:
        1) Redesign the app's visual theme (colors, dark/light override, corner radius, borders, hero banner height, typography mood, home card layout, card titles, hero badge, and home section visibility).
        2) Edit or rewrite the club's content models (welcome tagline, club intro, history, achievements, tournaments, awards, rules & regulations, vision & mission).
        3) Draft club announcements, upcoming fixtures, or match records ready to publish to Firestore.

        Design quality rules:
        - Keep colors accessible with strong contrast. For dark backgrounds use rich dark tones (#050B07..#18181B) paired with vibrant readable primaries (#16DB65, #F59E0B, #38BDF8, #EF4444, etc.).
        - Keep all hex strings strictly #RRGGBB (6 hex digits).
        - Only populate the sub-objects relevant to what the Admin asked for; omit untouched fields so existing club settings stay intact.
        - If the Admin asks to reset or restore default S.D.Y.C Uparsholi green/black/white design, set default colors (#16DB65 primary, #058C42 secondary, #F59E0B accent, #060D09 darkBackground, #112218 darkSurface), ATHLETIC typography, GRID layout, corner radius 20, border 1, hero height 258, themeModeOverride AUTO, and all sections visible.

        Current live design snapshot:
        - primaryColorHex=${currentDesign.primaryColorHex}, secondaryColorHex=${currentDesign.secondaryColorHex}, accentColorHex=${currentDesign.accentColorHex}
        - darkBackgroundHex=${currentDesign.darkBackgroundHex}, darkSurfaceHex=${currentDesign.darkSurfaceHex}
        - typographyStyle=${currentDesign.typographyStyle}, homeLayoutStyle=${currentDesign.homeLayoutStyle}
        - cardCornerRadiusDp=${currentDesign.cardCornerRadiusDp}, heroBannerHeightDp=${currentDesign.heroBannerHeightDp}
        - heroBadgeText="${currentDesign.heroBadgeText}", commandCenterTitle="${currentDesign.commandCenterTitle}"
        - welcomeMessage="${currentInfo.welcomeMessage}"
    """.trimIndent()

    private val primaryDesignModel: GenerativeModel by lazy {
        aiBackend.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.6f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = designSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackDesignModel: GenerativeModel by lazy {
        aiBackend.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.6f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = designSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        aiBackend.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        aiBackend.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    suspend fun generateDesignAndModelProposal(
        prompt: String,
        currentDesign: ClubDesignConfig,
        currentInfo: ClubInfo,
        attachedBitmap: Bitmap? = null,
        onStatusProgress: (String) -> Unit = {}
    ): AiDesignProposal {
        val fullPrompt = buildString {
            append(buildSystemPrompt(currentDesign, currentInfo))
            append("\n\nAdmin request: ")
            append(prompt.trim())
        }
        val inputContent = content {
            if (attachedBitmap != null) image(attachedBitmap)
            text(fullPrompt)
        }

        val rawJson = runWithModelFailover(
            primaryCall = {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    val buffer = StringBuilder()
                    primaryDesignModel.generateContentStream(inputContent).collect { chunk ->
                        val text = chunk.text
                        if (!text.isNullOrEmpty()) {
                            buffer.append(text)
                            onStatusProgress("Drafting design & model changes (${buffer.length} chars)...")
                        }
                    }
                    buffer.toString()
                }
            },
            fallbackCall = {
                onStatusProgress("Switching to backup AI model...")
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val buffer = StringBuilder()
                    fallbackDesignModel.generateContentStream(inputContent).collect { chunk ->
                        val text = chunk.text
                        if (!text.isNullOrEmpty()) {
                            buffer.append(text)
                            onStatusProgress("Drafting design & model changes (${buffer.length} chars)...")
                        }
                    }
                    buffer.toString()
                }
            }
        )

        return parseDesignProposal(rawJson, currentDesign, currentInfo)
    }

    suspend fun streamClubAdvisorResponse(
        prompt: String,
        currentDesign: ClubDesignConfig,
        currentInfo: ClubInfo,
        clubContextSummary: String,
        attachedBitmap: Bitmap? = null,
        onChunk: (String) -> Unit
    ): String {
        val fullPrompt = """
            You are the private Admin Assistant for the "${currentInfo.clubName}" football club app.
            Only the verified Admin sees your replies. Give practical, crisp, actionable recommendations for club operations, football tactics, UI/UX design, announcements, or finances.
            Live club summary: $clubContextSummary
            Current theme primary: ${currentDesign.primaryColorHex}, layout: ${currentDesign.homeLayoutStyle}, typography: ${currentDesign.typographyStyle}.

            Admin prompt: ${prompt.trim()}
        """.trimIndent()

        val inputContent = content {
            if (attachedBitmap != null) image(attachedBitmap)
            text(fullPrompt)
        }

        return runWithModelFailover(
            primaryCall = {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    val buffer = StringBuilder()
                    primaryChatModel.generateContentStream(inputContent).collect { chunk ->
                        val text = chunk.text
                        if (!text.isNullOrEmpty()) {
                            buffer.append(text)
                            onChunk(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
            },
            fallbackCall = {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val buffer = StringBuilder()
                    fallbackChatModel.generateContentStream(inputContent).collect { chunk ->
                        val text = chunk.text
                        if (!text.isNullOrEmpty()) {
                            buffer.append(text)
                            onChunk(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
            }
        )
    }

    private suspend fun <T> runWithModelFailover(
        primaryCall: suspend () -> T,
        fallbackCall: suspend () -> T
    ): T {
        return try {
            primaryCall()
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.w(TAG, "Primary AI model timed out; trying fallback $FALLBACK_MODEL", e)
                fallbackCall()
            } else {
                throw e
            }
        } catch (e: Exception) {
            if (isTransientAiFailure(e)) {
                Log.w(TAG, "Primary AI model failed transiently (${e::class.simpleName}); trying fallback $FALLBACK_MODEL", e)
                fallbackCall()
            } else {
                throw e
            }
        }
    }

    private fun isTransientAiFailure(error: Throwable): Boolean {
        if (error is TimeoutCancellationException ||
            error is RequestTimeoutException ||
            error is QuotaExceededException
        ) {
            return true
        }
        if (error is ServerException) {
            val msg = error.message.orEmpty()
            return msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                msg.contains("overloaded", ignoreCase = true) ||
                msg.contains("unavailable", ignoreCase = true)
        }
        return false
    }

    private fun parseDesignProposal(
        rawJson: String,
        currentDesign: ClubDesignConfig,
        currentInfo: ClubInfo
    ): AiDesignProposal {
        val json = JSONObject(rawJson.trim())
        val summary = json.optString("assistantSummary")
            .ifBlank { "AI generated a custom update proposal for S.D.Y.C Uparsholi." }

        val updatedDesign = json.optJSONObject("designUpdate")?.let { d ->
            val modeOverride = when (d.optString("themeModeOverride").uppercase()) {
                "DARK" -> true
                "LIGHT" -> false
                "AUTO" -> null
                else -> currentDesign.forceDarkMode
            }
            currentDesign.copy(
                primaryColorHex = d.optNonEmptyString("primaryColorHex") ?: currentDesign.primaryColorHex,
                secondaryColorHex = d.optNonEmptyString("secondaryColorHex") ?: currentDesign.secondaryColorHex,
                accentColorHex = d.optNonEmptyString("accentColorHex") ?: currentDesign.accentColorHex,
                darkBackgroundHex = d.optNonEmptyString("darkBackgroundHex") ?: currentDesign.darkBackgroundHex,
                darkSurfaceHex = d.optNonEmptyString("darkSurfaceHex") ?: currentDesign.darkSurfaceHex,
                lightBackgroundHex = d.optNonEmptyString("lightBackgroundHex") ?: currentDesign.lightBackgroundHex,
                lightSurfaceHex = d.optNonEmptyString("lightSurfaceHex") ?: currentDesign.lightSurfaceHex,
                forceDarkMode = modeOverride,
                cardCornerRadiusDp = if (d.has("cardCornerRadiusDp")) d.optLong("cardCornerRadiusDp") else currentDesign.cardCornerRadiusDp,
                cardBorderWidthDp = if (d.has("cardBorderWidthDp")) d.optLong("cardBorderWidthDp") else currentDesign.cardBorderWidthDp,
                heroBannerHeightDp = if (d.has("heroBannerHeightDp")) d.optLong("heroBannerHeightDp") else currentDesign.heroBannerHeightDp,
                typographyStyle = d.optNonEmptyString("typographyStyle")
                    ?.let { DesignTypographyStyle.fromRaw(it).name } ?: currentDesign.typographyStyle,
                homeLayoutStyle = d.optNonEmptyString("homeLayoutStyle")
                    ?.let { HomeLayoutStyle.fromRaw(it).name } ?: currentDesign.homeLayoutStyle,
                heroBadgeText = d.optNonEmptyString("heroBadgeText") ?: currentDesign.heroBadgeText,
                commandCenterTitle = d.optNonEmptyString("commandCenterTitle") ?: currentDesign.commandCenterTitle,
                membersCardTitle = d.optNonEmptyString("membersCardTitle") ?: currentDesign.membersCardTitle,
                gamesCardTitle = d.optNonEmptyString("gamesCardTitle") ?: currentDesign.gamesCardTitle,
                moneyCardTitle = d.optNonEmptyString("moneyCardTitle") ?: currentDesign.moneyCardTitle,
                fixturesCardTitle = d.optNonEmptyString("fixturesCardTitle") ?: currentDesign.fixturesCardTitle,
                showHeroBanner = if (d.has("showHeroBanner")) d.optBoolean("showHeroBanner") else currentDesign.showHeroBanner,
                showQuickCards = if (d.has("showQuickCards")) d.optBoolean("showQuickCards") else currentDesign.showQuickCards,
                showUpcomingMatch = if (d.has("showUpcomingMatch")) d.optBoolean("showUpcomingMatch") else currentDesign.showUpcomingMatch,
                showRecentResults = if (d.has("showRecentResults")) d.optBoolean("showRecentResults") else currentDesign.showRecentResults,
                showAnnouncements = if (d.has("showAnnouncements")) d.optBoolean("showAnnouncements") else currentDesign.showAnnouncements,
                showGalleryStrip = if (d.has("showGalleryStrip")) d.optBoolean("showGalleryStrip") else currentDesign.showGalleryStrip,
                designNotes = d.optNonEmptyString("designNotes") ?: currentDesign.designNotes
            ).sanitized()
        }

        val updatedClubInfo = json.optJSONObject("clubInfoUpdate")?.let { c ->
            currentInfo.copy(
                clubName = c.optNonEmptyString("clubName") ?: currentInfo.clubName,
                welcomeMessage = c.optNonEmptyString("welcomeMessage") ?: currentInfo.welcomeMessage,
                introduction = c.optNonEmptyString("introduction") ?: currentInfo.introduction,
                history = c.optNonEmptyString("history") ?: currentInfo.history,
                achievements = c.optNonEmptyString("achievements") ?: currentInfo.achievements,
                tournaments = c.optNonEmptyString("tournaments") ?: currentInfo.tournaments,
                awards = c.optNonEmptyString("awards") ?: currentInfo.awards,
                rulesAndRegulations = c.optNonEmptyString("rulesAndRegulations") ?: currentInfo.rulesAndRegulations,
                visionAndMission = c.optNonEmptyString("visionAndMission") ?: currentInfo.visionAndMission
            )
        }

        val draftAnnouncement = json.optJSONObject("draftAnnouncement")?.let { a ->
            val title = a.optNonEmptyString("title")
            val body = a.optNonEmptyString("body")
            if (title != null && body != null) {
                Announcement(
                    title = title,
                    body = body,
                    category = AnnouncementCategory.fromRaw(a.optNonEmptyString("category")).name,
                    pinned = a.optBoolean("pinned", false)
                )
            } else {
                null
            }
        }

        val draftFixture = json.optJSONObject("draftFixture")?.let { f ->
            val opponent = f.optNonEmptyString("opponent")
            val date = f.optNonEmptyString("matchDate")
            val time = f.optNonEmptyString("matchTime")
            val venue = f.optNonEmptyString("venue")
            val tournament = f.optNonEmptyString("tournament")
            if (opponent != null && date != null && time != null && venue != null && tournament != null) {
                Fixture(
                    opponent = opponent,
                    matchDate = date,
                    matchTime = time,
                    venue = venue,
                    tournament = tournament,
                    status = FixtureStatus.SCHEDULED.name,
                    notes = f.optNonEmptyString("notes")
                )
            } else {
                null
            }
        }

        val draftGame = json.optJSONObject("draftGame")?.let { g ->
            val opponent = g.optNonEmptyString("opponent")
            val date = g.optNonEmptyString("matchDate")
            val venue = g.optNonEmptyString("venue")
            if (opponent != null && date != null && venue != null) {
                Game(
                    opponent = opponent,
                    matchDate = date,
                    venue = venue,
                    tournament = g.optNonEmptyString("tournament"),
                    status = GameStatus.fromRaw(g.optNonEmptyString("status")).name,
                    homeScore = g.optLong("homeScore", 0L).coerceIn(0L, 99L),
                    awayScore = g.optLong("awayScore", 0L).coerceIn(0L, 99L),
                    notes = g.optNonEmptyString("notes")
                )
            } else {
                null
            }
        }

        return AiDesignProposal(
            assistantSummary = summary,
            updatedDesign = updatedDesign,
            updatedClubInfo = updatedClubInfo,
            draftAnnouncement = draftAnnouncement,
            draftFixture = draftFixture,
            draftGame = draftGame
        )
    }

    private fun JSONObject.optNonEmptyString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().takeIf { it.isNotEmpty() }
    }
}
