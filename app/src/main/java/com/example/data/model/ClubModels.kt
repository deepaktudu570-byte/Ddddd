package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MemberPosition(val label: String) {
    Goalkeeper("Goalkeeper"),
    Defender("Defender"),
    Midfielder("Midfielder"),
    Forward("Forward"),
    Coach("Coach"),
    Staff("Staff");

    companion object {
        fun fromRaw(raw: String?): MemberPosition =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: Midfielder
    }
}

enum class GameStatus(val label: String) {
    UPCOMING("Upcoming"),
    LIVE("Live"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): GameStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMPLETED
    }
}

enum class FixtureStatus(val label: String) {
    SCHEDULED("Scheduled"),
    POSTPONED("Postponed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): FixtureStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SCHEDULED
    }
}

enum class MoneyRecordType(val label: String) {
    CONTRIBUTION("Contribution"),
    EXPENSE("Expense"),
    SPONSORSHIP("Sponsorship");

    companion object {
        fun fromRaw(raw: String?): MoneyRecordType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CONTRIBUTION
    }
}

enum class MoneyStatus(val label: String) {
    PAID("Paid"),
    PENDING("Pending");

    companion object {
        fun fromRaw(raw: String?): MoneyStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PAID
    }
}

enum class GalleryAlbum(val label: String) {
    TOURNAMENTS("Tournaments"),
    MATCHES("Matches"),
    CELEBRATIONS("Celebrations"),
    TEAM_PHOTOS("Team Photos");

    companion object {
        fun fromRaw(raw: String?): GalleryAlbum =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: MATCHES
    }
}

enum class AnnouncementCategory(val label: String) {
    MATCH("Match"),
    NOTICE("Notice"),
    FINANCE("Finance"),
    GALLERY("Gallery"),
    GENERAL("General");

    companion object {
        fun fromRaw(raw: String?): AnnouncementCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val name: String = "",
    val jerseyNumber: Long = 0L,
    val position: String = MemberPosition.Midfielder.label,
    val phone: String = "",
    val email: String? = null,
    val roleNote: String? = null,
    val photoBase64: String? = null,
    val photoUrl: String? = null,
    val joinedDate: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("name", name.trim().take(80))
        put("jerseyNumber", jerseyNumber.coerceIn(0L, 99L))
        put("position", MemberPosition.fromRaw(position).label)
        put("phone", phone.trim().take(30))
        email?.trim()?.takeIf { it.isNotEmpty() }?.let { put("email", it.take(100)) }
        roleNote?.trim()?.takeIf { it.isNotEmpty() }?.let { put("roleNote", it.take(60)) }
        photoBase64?.takeIf { it.isNotEmpty() }?.let { put("photoBase64", it.take(450000)) }
        photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { put("photoUrl", it.take(500)) }
        joinedDate?.trim()?.takeIf { it.isNotEmpty() }?.let { put("joinedDate", it.take(40)) }
        put("active", active)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("name", name.trim().take(80))
        put("jerseyNumber", jerseyNumber.coerceIn(0L, 99L))
        put("position", MemberPosition.fromRaw(position).label)
        put("phone", phone.trim().take(30))
        email?.trim()?.takeIf { it.isNotEmpty() }?.let { put("email", it.take(100)) }
        roleNote?.trim()?.takeIf { it.isNotEmpty() }?.let { put("roleNote", it.take(60)) }
        photoBase64?.takeIf { it.isNotEmpty() }?.let { put("photoBase64", it.take(450000)) }
        photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { put("photoUrl", it.take(500)) }
        joinedDate?.trim()?.takeIf { it.isNotEmpty() }?.let { put("joinedDate", it.take(40)) }
        put("active", active)
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Game(
    @DocumentId val id: String = "",
    val opponent: String = "",
    val matchDate: String = "",
    val matchTime: String? = null,
    val venue: String = "",
    val tournament: String? = null,
    val status: String = GameStatus.UPCOMING.name,
    val homeScore: Long = 0L,
    val awayScore: Long = 0L,
    val resultLabel: String? = null,
    val scorers: String? = null,
    val notes: String? = null,
    val photoBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun computedResultLabel(): String {
        val gStatus = GameStatus.fromRaw(status)
        if (gStatus == GameStatus.UPCOMING) return "UPCOMING"
        if (gStatus == GameStatus.LIVE) return "LIVE"
        return when {
            homeScore > awayScore -> "WIN"
            homeScore < awayScore -> "LOSS"
            else -> "DRAW"
        }
    }

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("opponent", opponent.trim().take(80))
        put("matchDate", matchDate.trim().take(40))
        matchTime?.trim()?.takeIf { it.isNotEmpty() }?.let { put("matchTime", it.take(30)) }
        put("venue", venue.trim().take(100))
        tournament?.trim()?.takeIf { it.isNotEmpty() }?.let { put("tournament", it.take(80)) }
        put("status", GameStatus.fromRaw(status).name)
        put("homeScore", homeScore.coerceIn(0L, 99L))
        put("awayScore", awayScore.coerceIn(0L, 99L))
        put("resultLabel", computedResultLabel())
        scorers?.trim()?.takeIf { it.isNotEmpty() }?.let { put("scorers", it.take(200)) }
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { put("notes", it.take(500)) }
        photoBase64?.takeIf { it.isNotEmpty() }?.let { put("photoBase64", it.take(450000)) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("opponent", opponent.trim().take(80))
        put("matchDate", matchDate.trim().take(40))
        matchTime?.trim()?.takeIf { it.isNotEmpty() }?.let { put("matchTime", it.take(30)) }
        put("venue", venue.trim().take(100))
        tournament?.trim()?.takeIf { it.isNotEmpty() }?.let { put("tournament", it.take(80)) }
        put("status", GameStatus.fromRaw(status).name)
        put("homeScore", homeScore.coerceIn(0L, 99L))
        put("awayScore", awayScore.coerceIn(0L, 99L))
        put("resultLabel", computedResultLabel())
        scorers?.trim()?.takeIf { it.isNotEmpty() }?.let { put("scorers", it.take(200)) }
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { put("notes", it.take(500)) }
        photoBase64?.takeIf { it.isNotEmpty() }?.let { put("photoBase64", it.take(450000)) }
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Fixture(
    @DocumentId val id: String = "",
    val opponent: String = "",
    val matchDate: String = "",
    val matchTime: String = "",
    val venue: String = "",
    val tournament: String = "",
    val status: String = FixtureStatus.SCHEDULED.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("opponent", opponent.trim().take(80))
        put("matchDate", matchDate.trim().take(40))
        put("matchTime", matchTime.trim().take(30))
        put("venue", venue.trim().take(100))
        put("tournament", tournament.trim().take(80))
        put("status", FixtureStatus.fromRaw(status).name)
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { put("notes", it.take(300)) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("opponent", opponent.trim().take(80))
        put("matchDate", matchDate.trim().take(40))
        put("matchTime", matchTime.trim().take(30))
        put("venue", venue.trim().take(100))
        put("tournament", tournament.trim().take(80))
        put("status", FixtureStatus.fromRaw(status).name)
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { put("notes", it.take(300)) }
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class MoneyRecord(
    @DocumentId val id: String = "",
    val memberId: String? = null,
    val memberName: String = "",
    val amount: Double = 0.0,
    val recordType: String = MoneyRecordType.CONTRIBUTION.name,
    val status: String = MoneyStatus.PAID.name,
    val paymentDate: String = "",
    val monthYear: String = "",
    val purpose: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        memberId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("memberId", it.take(128)) }
        put("memberName", memberName.trim().take(80))
        put("amount", amount.coerceIn(0.0, 10_000_000.0))
        put("recordType", MoneyRecordType.fromRaw(recordType).name)
        put("status", MoneyStatus.fromRaw(status).name)
        put("paymentDate", paymentDate.trim().take(40))
        put("monthYear", monthYear.trim().take(20))
        put("purpose", purpose.trim().take(120))
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { put("notes", it.take(300)) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        memberId?.trim()?.takeIf { it.isNotEmpty() }?.let { put("memberId", it.take(128)) }
        put("memberName", memberName.trim().take(80))
        put("amount", amount.coerceIn(0.0, 10_000_000.0))
        put("recordType", MoneyRecordType.fromRaw(recordType).name)
        put("status", MoneyStatus.fromRaw(status).name)
        put("paymentDate", paymentDate.trim().take(40))
        put("monthYear", monthYear.trim().take(20))
        put("purpose", purpose.trim().take(120))
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { put("notes", it.take(300)) }
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class GalleryPhoto(
    @DocumentId val id: String = "",
    val title: String = "",
    val album: String = GalleryAlbum.MATCHES.label,
    val caption: String? = null,
    val photoBase64: String? = null,
    val photoUrl: String? = null,
    val takenDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().take(100))
        put("album", GalleryAlbum.fromRaw(album).label)
        caption?.trim()?.takeIf { it.isNotEmpty() }?.let { put("caption", it.take(300)) }
        photoBase64?.takeIf { it.isNotEmpty() }?.let { put("photoBase64", it.take(450000)) }
        photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { put("photoUrl", it.take(500)) }
        takenDate?.trim()?.takeIf { it.isNotEmpty() }?.let { put("takenDate", it.take(40)) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().take(100))
        put("album", GalleryAlbum.fromRaw(album).label)
        caption?.trim()?.takeIf { it.isNotEmpty() }?.let { put("caption", it.take(300)) }
        photoBase64?.takeIf { it.isNotEmpty() }?.let { put("photoBase64", it.take(450000)) }
        photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { put("photoUrl", it.take(500)) }
        takenDate?.trim()?.takeIf { it.isNotEmpty() }?.let { put("takenDate", it.take(40)) }
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = AnnouncementCategory.NOTICE.name,
    val pinned: Boolean = false,
    val attachmentName: String? = null,
    val attachmentText: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().take(120))
        put("body", body.trim().take(2000))
        put("category", AnnouncementCategory.fromRaw(category).name)
        put("pinned", pinned)
        attachmentName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("attachmentName", it.take(120)) }
        attachmentText?.trim()?.takeIf { it.isNotEmpty() }?.let { put("attachmentText", it.take(1000)) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().take(120))
        put("body", body.trim().take(2000))
        put("category", AnnouncementCategory.fromRaw(category).name)
        put("pinned", pinned)
        attachmentName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("attachmentName", it.take(120)) }
        attachmentText?.trim()?.takeIf { it.isNotEmpty() }?.let { put("attachmentText", it.take(1000)) }
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class ClubInfo(
    @DocumentId val id: String = "profile",
    val clubName: String = "S.D.Y.C Uparsholi",
    val welcomeMessage: String = "Welcome to the official digital home of S.D.Y.C Uparsholi Football Club — Unity, Discipline & Passion on Every Pitch.",
    val contactPerson: String = "Deepak Tudu",
    val mobileNumber: String = "",
    val whatsappNumber: String = "",
    val email: String = "tududeepak29@gmail.com",
    val locationName: String = "Uparsholi Football Ground",
    val mapsUrl: String = "https://maps.google.com/?q=Uparsholi",
    val facebookUrl: String = "",
    val instagramUrl: String = "",
    val youtubeUrl: String = "",
    val introduction: String = "S.D.Y.C Uparsholi is a community-driven football club dedicated to nurturing local talent, teamwork, and competitive sportsmanship across regional tournaments.",
    val history: String = "Founded by passionate players and supporters of Uparsholi, the club has grown into a disciplined squad competing across district and invitational football tournaments.",
    val achievements: String = "Consistent semifinalists and champions across regional knockout and league football competitions.",
    val tournaments: String = "District Invitational Cup, Monsoon Knockout Shield, Winter Championship League.",
    val awards: String = "Fair Play Honours, Golden Boot & Best Goalkeeper citations across local tournaments.",
    val rulesAndRegulations: String = "1. Punctuality at training and match kickoffs.\n2. Respect referees, teammates, and opponents.\n3. Maintain club kit and contribute monthly club dues transparently.\n4. Zero tolerance for unsporting conduct.",
    val visionAndMission: String = "Vision: To build a proud, self-sustaining football institution in Uparsholi.\nMission: Empower youth through structured coaching, transparent club governance, and competitive football.",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toSaveMap(): Map<String, Any> = buildMap {
        put("clubName", clubName.trim().ifEmpty { "S.D.Y.C Uparsholi" }.take(80))
        put("welcomeMessage", welcomeMessage.trim().ifEmpty { "Welcome to S.D.Y.C Uparsholi." }.take(300))
        contactPerson.trim().takeIf { it.isNotEmpty() }?.let { put("contactPerson", it.take(80)) }
        mobileNumber.trim().takeIf { it.isNotEmpty() }?.let { put("mobileNumber", it.take(30)) }
        whatsappNumber.trim().takeIf { it.isNotEmpty() }?.let { put("whatsappNumber", it.take(30)) }
        email.trim().takeIf { it.isNotEmpty() }?.let { put("email", it.take(100)) }
        locationName.trim().takeIf { it.isNotEmpty() }?.let { put("locationName", it.take(150)) }
        mapsUrl.trim().takeIf { it.isNotEmpty() }?.let { put("mapsUrl", it.take(400)) }
        facebookUrl.trim().takeIf { it.isNotEmpty() }?.let { put("facebookUrl", it.take(300)) }
        instagramUrl.trim().takeIf { it.isNotEmpty() }?.let { put("instagramUrl", it.take(300)) }
        youtubeUrl.trim().takeIf { it.isNotEmpty() }?.let { put("youtubeUrl", it.take(300)) }
        introduction.trim().takeIf { it.isNotEmpty() }?.let { put("introduction", it.take(1500)) }
        history.trim().takeIf { it.isNotEmpty() }?.let { put("history", it.take(2000)) }
        achievements.trim().takeIf { it.isNotEmpty() }?.let { put("achievements", it.take(1500)) }
        tournaments.trim().takeIf { it.isNotEmpty() }?.let { put("tournaments", it.take(1500)) }
        awards.trim().takeIf { it.isNotEmpty() }?.let { put("awards", it.take(1500)) }
        rulesAndRegulations.trim().takeIf { it.isNotEmpty() }?.let { put("rulesAndRegulations", it.take(2000)) }
        visionAndMission.trim().takeIf { it.isNotEmpty() }?.let { put("visionAndMission", it.take(1500)) }
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AdminSecurityConfig(
    @DocumentId val id: String = "security",
    val passwordHash: String = "",
    val salt: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class DesignTypographyStyle(val label: String) {
    ATHLETIC("Athletic Condensed"),
    MODERN("Modern Clean"),
    TECH_MONO("Tactical Mono");

    companion object {
        fun fromRaw(raw: String?): DesignTypographyStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ATHLETIC
    }
}

enum class HomeLayoutStyle(val label: String) {
    GRID("2x2 Cards Grid"),
    LIST("Full-Width List"),
    COMPACT("Compact Dashboard");

    companion object {
        fun fromRaw(raw: String?): HomeLayoutStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GRID
    }
}

@Keep
@IgnoreExtraProperties
data class ClubDesignConfig(
    @DocumentId val id: String = "config",
    val primaryColorHex: String = "#16DB65",
    val secondaryColorHex: String = "#058C42",
    val accentColorHex: String = "#F59E0B",
    val darkBackgroundHex: String = "#060D09",
    val darkSurfaceHex: String = "#112218",
    val lightBackgroundHex: String = "#F3F7F4",
    val lightSurfaceHex: String = "#FFFFFF",
    val forceDarkMode: Boolean? = null,
    val cardCornerRadiusDp: Long = 20L,
    val cardBorderWidthDp: Long = 1L,
    val heroBannerHeightDp: Long = 258L,
    val typographyStyle: String = DesignTypographyStyle.ATHLETIC.name,
    val homeLayoutStyle: String = HomeLayoutStyle.GRID.name,
    val heroBadgeText: String = "OFFICIAL CLUB APP",
    val commandCenterTitle: String = "CLUB COMMAND CENTER",
    val membersCardTitle: String = "MEMBERS",
    val gamesCardTitle: String = "ALL GAMES",
    val moneyCardTitle: String = "MONEY COLLECTION",
    val fixturesCardTitle: String = "ALL FIXTURES",
    val showHeroBanner: Boolean = true,
    val showQuickCards: Boolean = true,
    val showUpcomingMatch: Boolean = true,
    val showRecentResults: Boolean = true,
    val showAnnouncements: Boolean = true,
    val showGalleryStrip: Boolean = true,
    val designNotes: String = "Default S.D.Y.C Uparsholi championship dark green, black & white look.",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        fun sanitizeHex(candidate: String?, fallback: String): String {
            val cleaned = candidate?.trim()?.uppercase() ?: return fallback
            return if (HEX_REGEX.matches(cleaned)) cleaned else fallback
        }
    }

    fun sanitized(): ClubDesignConfig = copy(
        primaryColorHex = sanitizeHex(primaryColorHex, "#16DB65"),
        secondaryColorHex = sanitizeHex(secondaryColorHex, "#058C42"),
        accentColorHex = sanitizeHex(accentColorHex, "#F59E0B"),
        darkBackgroundHex = sanitizeHex(darkBackgroundHex, "#060D09"),
        darkSurfaceHex = sanitizeHex(darkSurfaceHex, "#112218"),
        lightBackgroundHex = sanitizeHex(lightBackgroundHex, "#F3F7F4"),
        lightSurfaceHex = sanitizeHex(lightSurfaceHex, "#FFFFFF"),
        cardCornerRadiusDp = cardCornerRadiusDp.coerceIn(4L, 32L),
        cardBorderWidthDp = cardBorderWidthDp.coerceIn(0L, 4L),
        heroBannerHeightDp = heroBannerHeightDp.coerceIn(160L, 340L),
        typographyStyle = DesignTypographyStyle.fromRaw(typographyStyle).name,
        homeLayoutStyle = HomeLayoutStyle.fromRaw(homeLayoutStyle).name,
        heroBadgeText = heroBadgeText.trim().ifEmpty { "OFFICIAL CLUB APP" }.take(40),
        commandCenterTitle = commandCenterTitle.trim().ifEmpty { "CLUB COMMAND CENTER" }.take(60),
        membersCardTitle = membersCardTitle.trim().ifEmpty { "MEMBERS" }.take(40),
        gamesCardTitle = gamesCardTitle.trim().ifEmpty { "ALL GAMES" }.take(40),
        moneyCardTitle = moneyCardTitle.trim().ifEmpty { "MONEY COLLECTION" }.take(40),
        fixturesCardTitle = fixturesCardTitle.trim().ifEmpty { "ALL FIXTURES" }.take(40),
        designNotes = designNotes.trim().take(500)
    )

    fun toSaveMap(): Map<String, Any> {
        val clean = sanitized()
        return buildMap {
            put("primaryColorHex", clean.primaryColorHex)
            put("secondaryColorHex", clean.secondaryColorHex)
            put("accentColorHex", clean.accentColorHex)
            put("darkBackgroundHex", clean.darkBackgroundHex)
            put("darkSurfaceHex", clean.darkSurfaceHex)
            put("lightBackgroundHex", clean.lightBackgroundHex)
            put("lightSurfaceHex", clean.lightSurfaceHex)
            clean.forceDarkMode?.let { put("forceDarkMode", it) }
            put("cardCornerRadiusDp", clean.cardCornerRadiusDp)
            put("cardBorderWidthDp", clean.cardBorderWidthDp)
            put("heroBannerHeightDp", clean.heroBannerHeightDp)
            put("typographyStyle", clean.typographyStyle)
            put("homeLayoutStyle", clean.homeLayoutStyle)
            put("heroBadgeText", clean.heroBadgeText)
            put("commandCenterTitle", clean.commandCenterTitle)
            put("membersCardTitle", clean.membersCardTitle)
            put("gamesCardTitle", clean.gamesCardTitle)
            put("moneyCardTitle", clean.moneyCardTitle)
            put("fixturesCardTitle", clean.fixturesCardTitle)
            put("showHeroBanner", clean.showHeroBanner)
            put("showQuickCards", clean.showQuickCards)
            put("showUpcomingMatch", clean.showUpcomingMatch)
            put("showRecentResults", clean.showRecentResults)
            put("showAnnouncements", clean.showAnnouncements)
            put("showGalleryStrip", clean.showGalleryStrip)
            if (clean.designNotes.isNotEmpty()) put("designNotes", clean.designNotes)
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

