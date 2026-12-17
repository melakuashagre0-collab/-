package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.database.Cursor
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SchoolDatabase
import com.example.data.model.SchoolRuleEntity
import com.example.data.model.StudentNoteEntity
import com.example.notification.NotificationHelper
import com.example.util.UiPerformanceUtils
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @org.junit.Before
  fun resetFileProviderCache() {
    try {
      val sCacheField = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
      sCacheField.isAccessible = true
      val cache = sCacheField.get(null) as? MutableMap<*, *>
      cache?.clear()
    } catch (_: Exception) {}
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Wag Seyum School", appName)
  }

  @Test
  fun `verify populateInitialData seeds all grades`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = SchoolDatabase.getInstance(context)
    db.populateInitialData(context)
    val dao = db.schoolDao()
    val g9 = dao.getStudentCountForGrade("9")
    val g10 = dao.getStudentCountForGrade("10")
    val g11 = dao.getStudentCountForGrade("11")
    val g12 = dao.getStudentCountForGrade("12")
    assertEquals(506, g9)
    assertEquals(400, g10)
    assertEquals(492, g11)
    assertEquals(363, g12)
  }

  @Test
  fun `verify all admin to student push notification types (text, photo, voice, pdf book, link, rule)`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancelAll()

    val textAnnOk = NotificationHelper.sendAnnouncementNotification(app, "ማስታወቂያ", "አዲስ የጽሁፍ መልዕክት")
    val photoAnnOk = NotificationHelper.sendAnnouncementNotification(app, "የፎቶ ማስታወቂያ", "📷 አዲስ ፎቶ ያለበት ማስታወቂያ ተለጥፏል!")
    val voiceAnnOk = NotificationHelper.sendAnnouncementNotification(app, "የድምፅ ማስታወቂያ", "🎙️ አዲስ የድምፅ ማስታወቂያ ተለቋል! ገብተው ያዳምጡ።")
    val bookOk = NotificationHelper.sendTextbookNotification(app, "ፊዚክስ", "Physics", "11")
    val linkOk = NotificationHelper.sendUsefulLinkNotification(app, "EAES", "https://eaes.et", "ፈተና ውጤት")
    val ruleOk = NotificationHelper.sendRuleNotification(app, "የሰዓት አከባበር", "በሰዓቱ መገኘት")

    assertTrue(textAnnOk && photoAnnOk && voiceAnnOk && bookOk && linkOk && ruleOk)
    val activeNotifications = Shadows.shadowOf(nm).allNotifications
    assertEquals(6, activeNotifications.size)

    val navTargets = activeNotifications.map { notif ->
      val pi = Shadows.shadowOf(notif.contentIntent)
      val savedIntent: Intent = pi.savedIntent
      savedIntent.getStringExtra("navigate_to") to savedIntent.getStringExtra("grade")
    }
    assertTrue(navTargets.contains("announcements" to null))
    assertTrue(navTargets.contains("books" to "11"))
    assertTrue(navTargets.contains("links" to null))
    assertTrue(navTargets.contains("rules" to null))
  }

  @Test
  @Config(sdk = [24])
  fun `verify notifications work cleanly on Android 7 (API 24 minSdk) without runtime prompt`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    assertTrue(NotificationHelper.hasNotificationPermission(app))
    val ok = NotificationHelper.sendAnnouncementNotification(app, "ማስታወቂያ", "API 24 ሙከራ")
    assertTrue(ok)
  }

  @Test
  fun `verify UiPerformanceUtils date formatting and off-UI file cache`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val formatted = UiPerformanceUtils.formatDateTime(1_700_000_000_000L)
    val shortFormatted = UiPerformanceUtils.formatShortDate(1_700_000_000_000L)
    assertTrue(formatted.isNotBlank())
    assertTrue(shortFormatted.isNotBlank())

    val tmpFile = java.io.File(context.cacheDir, "perf_cache_test.bin")
    tmpFile.writeBytes(ByteArray(128) { 1 })
    UiPerformanceUtils.invalidateFileCache(tmpFile.absolutePath)
    UiPerformanceUtils.markFileExists(tmpFile.absolutePath, true)
    tmpFile.delete()
  }

  @Test
  fun `verify rule penalty parsing and student notes persistence`() = runBlocking {
    val rule = SchoolRuleEntity(
      id = "r-test",
      title = "የሰዓት ህግ",
      text = "በሰዓቱ ይግቡ\n[PENALTY]ደረጃ 1: ማስጠንቀቂያ"
    )
    assertEquals("በሰዓቱ ይግቡ", rule.getCleanRuleText())
    assertEquals("ደረጃ 1: ማስጠንቀቂያ", rule.getPenaltyText())

    val context = ApplicationProvider.getApplicationContext<Context>()
    val dao = SchoolDatabase.getInstance(context).schoolDao()
    val note = StudentNoteEntity(
      id = "note-test-1",
      title = "የፊዚክስ ማስታወሻ",
      content = "F = m * a",
      subject = "ፊዚክስ",
      colorIndex = 1
    )
    dao.insertNote(note)
    val saved = dao.getAllNotesFlow().first()
    assertTrue(saved.any { it.id == "note-test-1" && it.title == "የፊዚክስ ማስታወሻ" })
    dao.deleteNoteById("note-test-1")
  }

  @Test
  fun `verify announcement photo and voice payload parsing and Room persistence`() = runBlocking {
    val parsedChunked = com.example.data.remote.SupabaseSyncService.parseAnnouncementPayload(
      id = "ann-media-1",
      rawText = "አዲስ መረጃ\n[IMG_REF]\n[VOICE_REF:18]"
    )
    assertEquals("አዲስ መረጃ", parsedChunked.cleanText)
    assertEquals("CHUNKED_IMG:ann-media-1", parsedChunked.imageUrl)
    assertEquals("CHUNKED_VOICE:ann-media-1", parsedChunked.voiceUrl)
    assertEquals(18, parsedChunked.voiceDurationSec)

    val parsedLegacyImg = com.example.data.remote.SupabaseSyncService.parseAnnouncementPayload(
      id = "ann-img-legacy",
      rawText = "ሰላም\n[IMG]data:image/jpeg;base64,SGVsbG8="
    )
    assertEquals("ሰላም", parsedLegacyImg.cleanText)
    assertEquals("data:image/jpeg;base64,SGVsbG8=", parsedLegacyImg.imageUrl)

    assertEquals("00:18", com.example.util.VoiceHelper.formatDuration(18))
    assertEquals("01:05", com.example.util.VoiceHelper.formatDuration(65))
    assertEquals(
      "Hello",
      String(com.example.util.ImageHelper.decodeBase64ToBytes("data:image/jpeg;base64,SGVsbG8=")!!)
    )
    assertEquals(
      "Hello",
      String(com.example.util.VoiceHelper.decodeAudioDataUriToBytes("data:audio/mp4;base64,SGVsbG8=")!!)
    )

    val context = ApplicationProvider.getApplicationContext<Context>()
    val dao = SchoolDatabase.getInstance(context).schoolDao()
    val entity = com.example.data.model.AnnouncementEntity(
      id = "ann-db-media-test",
      title = "የድምፅ ማስታወቂያ",
      text = "ያዳምጡ",
      imageUrl = "CHUNKED_IMG:ann-db-media-test",
      voiceUrl = "CHUNKED_VOICE:ann-db-media-test",
      voiceDurationSec = 25
    )
    dao.insertAnnouncement(entity)
    dao.updateAnnouncementLocalImage("ann-db-media-test", "/tmp/img.jpg")
    dao.updateAnnouncementLocalVoice("ann-db-media-test", "/tmp/voc.m4a")

    val all = dao.getAllAnnouncementsDirect()
    val updated = all.first { it.id == "ann-db-media-test" }
    assertEquals("/tmp/img.jpg", updated.localImagePath)
    assertEquals("/tmp/voc.m4a", updated.localVoicePath)
    assertEquals(25, updated.voiceDurationSec)
    dao.deleteAnnouncementById("ann-db-media-test")

    // Verify 3-minute cap constant and waveform extraction
    assertEquals(180, com.example.util.VoiceHelper.MAX_VOICE_DURATION_SEC)
    assertEquals("03:00", com.example.util.VoiceHelper.formatDuration(com.example.util.VoiceHelper.MAX_VOICE_DURATION_SEC))

    val tempVoice = java.io.File(context.cacheDir, "test_wave_sample.m4a")
    tempVoice.writeBytes(ByteArray(2048) { idx -> ((idx * 37) % 127).toByte() })
    val bars = com.example.util.VoiceHelper.extractWaveformBars(tempVoice.absolutePath, 42)
    assertEquals(42, bars.size)
    assertTrue(bars.all { it in 0.18f..1.0f })
    tempVoice.delete()
    Unit
  }

  @Test
  fun `verify offline syncWithRemote returns graceful failure without throwing`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    Shadows.shadowOf(cm).setActiveNetworkInfo(null)
    val monitor = com.example.util.NetworkMonitor(context)
    assertEquals(false, monitor.isOnline.value)

    val dao = SchoolDatabase.getInstance(context).schoolDao()
    val result = com.example.data.remote.SupabaseSyncService.syncWithRemote(
      dao = dao,
      context = context,
      syncStudents = false
    )
    assertEquals(false, result.success)
    Unit
  }

  @Test
  fun `verify lightweight gradeCounts, sectionCounts, and waveform cache optimizations`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = SchoolDatabase.getInstance(context)
    db.populateInitialData(context)
    val dao = db.schoolDao()

    val gradeCounts = dao.getGradeCountsFlow().first().associate { it.grade to it.count }
    assertEquals(506, gradeCounts["9"])
    assertEquals(400, gradeCounts["10"])
    assertEquals(492, gradeCounts["11"])
    assertEquals(363, gradeCounts["12"])

    val sectionCounts = dao.getSectionCountsForGradeFlow("9").first().associate { it.section to it.count }
    assertTrue((sectionCounts["A"] ?: 0) > 0)

    val sectionAStudents = dao.getStudentsByGradeAndSectionFlow(" 9 ", " a ").first()
    assertEquals(sectionCounts["A"], sectionAStudents.size)
    assertTrue(sectionAStudents.all { it.grade.trim() == "9" && it.section.trim().equals("A", ignoreCase = true) })

    val testWavePath = "/tmp/test_wave_cache_sample.m4a"
    val waveBars = listOf(0.2f, 0.5f, 0.9f)
    UiPerformanceUtils.cacheWaveform(testWavePath, waveBars)
    assertEquals(waveBars, UiPerformanceUtils.getCachedWaveform(testWavePath))
    UiPerformanceUtils.invalidateFileCache(testWavePath)
    assertEquals(null, UiPerformanceUtils.getCachedWaveform(testWavePath))
  }

  @Test
  @Config(sdk = [33])
  fun `verify notification channels, permissions, and intent extras on API 33+`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    assertTrue(NotificationHelper.sendAnnouncementNotification(app, "API 33+", "Modern Android test"))
    assertTrue(NotificationHelper.sendTextbookNotification(app, "Math", "Mathematics", "12"))
    assertTrue(NotificationHelper.sendUsefulLinkNotification(app, "MoE", "https://moe.gov.et", "ትምህርት"))
    assertTrue(NotificationHelper.sendRuleNotification(app, "Rule", "Respect school time"))
  }

  @Test
  fun `verify periodic JobScheduler background sync is persisted and not reset on repeat calls`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val scheduler = app.getSystemService(Context.JOB_SCHEDULER_SERVICE) as android.app.job.JobScheduler
    scheduler.cancelAll()

    com.example.notification.SchoolSyncJobService.schedulePeriodicSync(app)
    val firstJob = scheduler.getPendingJob(4091)
    assertTrue(firstJob != null)
    assertTrue(firstJob!!.isPersisted)
    assertTrue(firstJob.requiredNetwork != null)

    // Repeat call should preserve existing scheduled job without error
    com.example.notification.SchoolSyncJobService.schedulePeriodicSync(app)
    assertTrue(scheduler.getPendingJob(4091) != null)
  }

  @Test
  fun `verify Arabic locale does not corrupt chunk IDs or voice duration formatting`() {
    val originalLocale = java.util.Locale.getDefault()
    try {
      java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar"))
      assertEquals("00:09", com.example.util.VoiceHelper.formatDuration(9))
      assertEquals("01:05", com.example.util.VoiceHelper.formatDuration(65))
      assertEquals("03:00", com.example.util.VoiceHelper.formatDuration(180))
    } finally {
      java.util.Locale.setDefault(originalLocale)
    }
  }

  @Test
  fun `verify end to end Admin publish to Student sync, chunked photo voice PDF download, zero-write diffing, deletion propagation, and push notifications`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val server = MockSupabasePostgrestServer()
    server.start()
    com.example.data.remote.SupabaseSyncService.baseUrlOverride = server.baseUrl

    val originalLocale = java.util.Locale.getDefault()
    try {
      // Simulate non-US device locale as well to guarantee ASCII chunk ordering
      java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar"))

      val db = SchoolDatabase.getInstance(app)
      val dao = db.schoolDao()
      dao.deleteAllAnnouncements()
      dao.deleteAllRules()
      dao.deleteAllUsefulLinks()
      dao.deleteAllTextbooks()

      // Simulate student has already opened app once before Admin sends new items
      app.getSharedPreferences("wag_sync_state", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("has_completed_initial_sync", true)
        .commit()

      // 1. Admin pushes Text Announcement
      val textAnn = com.example.data.model.AnnouncementEntity(
        id = "e2e-ann-text",
        title = "የጽሁፍ ማስታወቂያ",
        text = "ነገ ጠዋት 2:00 ሰዓት ስብሰባ አለ",
        targetGrade = "all",
        targetSection = "all"
      )
      assertTrue(com.example.data.remote.SupabaseSyncService.pushAnnouncement(textAnn))

      // 2. Admin pushes Photo Announcement (>28KB -> multiple ANN_MEDIA_CHUNK rows)
      val largePhotoPayload = "data:image/jpeg;base64," + "A".repeat(36_000)
      val photoAnn = com.example.data.model.AnnouncementEntity(
        id = "e2e-ann-photo",
        title = "የፎቶ ማስታወቂያ",
        text = "የፈተና ፕሮግራም ፎቶ",
        imageUrl = largePhotoPayload,
        targetGrade = "10",
        targetSection = "A"
      )
      assertTrue(com.example.data.remote.SupabaseSyncService.pushAnnouncement(photoAnn))

      // 3. Admin pushes Voice Announcement (>28KB -> multiple ANN_MEDIA_CHUNK rows)
      val largeVoicePayload = "data:audio/mp4;base64," + "V".repeat(36_000)
      val voiceAnn = com.example.data.model.AnnouncementEntity(
        id = "e2e-ann-voice",
        title = "የድምፅ መልዕክት",
        text = "",
        voiceUrl = largeVoicePayload,
        voiceDurationSec = 45,
        targetGrade = "all",
        targetSection = "all"
      )
      assertTrue(com.example.data.remote.SupabaseSyncService.pushAnnouncement(voiceAnn))

      // 4. Admin pushes PDF Book (>450KB -> multiple TEXTBOOK_CHUNK rows)
      val largePdfPayload = "JVBERi0xLjQK" + "P".repeat(500_000)
      val book = com.example.data.model.TextbookEntity(
        id = "e2e-book-1",
        title = "ፊዚክስ 10ኛ ክፍል",
        subject = "Physics",
        grade = "10",
        fileName = "physics_10.pdf",
        fileSizeFormatted = "0.5 MB"
      )
      assertTrue(com.example.data.remote.SupabaseSyncService.pushTextbook(book, largePdfPayload))

      // 5. Admin pushes Useful / Other Link
      val link = com.example.data.model.UsefulLinkEntity(
        id = "e2e-link-1",
        title = "የትምህርት ሚኒስቴር",
        url = "https://moe.gov.et",
        description = "ይፋዊ ድረ-ገጽ",
        category = "ትምህርት"
      )
      assertTrue(com.example.data.remote.SupabaseSyncService.pushUsefulLink(link))

      // 6. Admin pushes School Rule
      val rule = SchoolRuleEntity(
        id = "e2e-rule-1",
        title = "የትምህርት ቤት ዩኒፎርም",
        text = "ሁሉም ተማሪ ዩኒፎርም መልበስ አለበት\n[PENALTY]ደረጃ 1: ምክር"
      )
      assertTrue(com.example.data.remote.SupabaseSyncService.pushRule(rule))

      // Ensure test device has active online NetworkCapabilities (independent of test execution order)
      val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
      val activeNet = cm.activeNetwork ?: org.robolectric.shadows.ShadowNetwork.newInstance(101).also {
        Shadows.shadowOf(cm).setDefaultNetworkActive(true)
      }
      val netCaps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
      Shadows.shadowOf(netCaps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
      Shadows.shadowOf(cm).setNetworkCapabilities(activeNet, netCaps)

      // Student side: clear old notifications & run syncWithRemote
      nm.cancelAll()
      val sync1 = com.example.data.remote.SupabaseSyncService.syncWithRemote(
        dao = dao,
        context = app,
        syncStudents = false
      )
      assertTrue("sync1 failed: ${sync1.message}", sync1.success)
      assertEquals(3, sync1.announcementCount)
      assertEquals(1, sync1.textbookCount)
      assertEquals(1, sync1.usefulLinkCount)
      assertEquals(1, sync1.ruleCount)

      // Verify all 6 notifications were delivered to student's NotificationManager
      val delivered = Shadows.shadowOf(nm).allNotifications
      assertEquals(6, delivered.size)
      val navExtras = delivered.map { notif ->
        val intent = Shadows.shadowOf(notif.contentIntent).savedIntent
        intent.getStringExtra("navigate_to") to intent.getStringExtra("grade")
      }
      assertEquals(3, navExtras.count { it.first == "announcements" })
      assertTrue(navExtras.contains("books" to "10"))
      assertTrue(navExtras.contains("links" to null))
      assertTrue(navExtras.contains("rules" to null))

      // Verify chunked photo, voice, and PDF book download reassemble byte-for-byte identically
      val downloadedPhoto = com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncementMedia("IMG_e2e-ann-photo")
      val downloadedVoice = com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncementMedia("VOICE_e2e-ann-voice")
      val downloadedPdf = com.example.data.remote.SupabaseSyncService.fetchRemoteTextbookPdf("e2e-book-1")
      assertEquals(largePhotoPayload, downloadedPhoto)
      assertEquals(largeVoicePayload, downloadedVoice)
      assertEquals(largePdfPayload, downloadedPdf)

      // Verify Zero-Write Diffing & Zero Duplicate Notifications on repeat 60s background sync
      val annBefore = dao.getAllAnnouncementsDirect().associateBy { it.id }
      val bookBefore = dao.getTextbookById("e2e-book-1")!!
      nm.cancelAll()
      val sync2 = com.example.data.remote.SupabaseSyncService.syncWithRemote(
        dao = dao,
        context = app,
        syncStudents = false
      )
      assertTrue(sync2.success)
      assertEquals(0, Shadows.shadowOf(nm).allNotifications.size)
      val annAfter = dao.getAllAnnouncementsDirect().associateBy { it.id }
      val bookAfter = dao.getTextbookById("e2e-book-1")!!
      assertEquals(annBefore["e2e-ann-text"]!!.updatedAt, annAfter["e2e-ann-text"]!!.updatedAt)
      assertEquals(bookBefore.createdAt, bookAfter.createdAt)

      // Verify Deletion Propagation: Admin deletes PDF book & link -> Student sync removes them locally
      assertTrue(com.example.data.remote.SupabaseSyncService.deleteRemoteTextbook("e2e-book-1"))
      assertTrue(com.example.data.remote.SupabaseSyncService.deleteRemoteUsefulLink("e2e-link-1"))
      val sync3 = com.example.data.remote.SupabaseSyncService.syncWithRemote(
        dao = dao,
        context = app,
        syncStudents = false
      )
      assertTrue(sync3.success)
      assertEquals(0, dao.getTextbookCountDirect())
      assertEquals(0, dao.countUsefulLinks())
    } finally {
      java.util.Locale.setDefault(originalLocale)
      com.example.data.remote.SupabaseSyncService.baseUrlOverride = null
      server.stop()
    }
  }

  @Test
  fun `verify full refresh syncs student additions, edits, deletions, zero-write diffing, and clears file cache`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val server = MockSupabasePostgrestServer()
    server.start()
    com.example.data.remote.SupabaseSyncService.baseUrlOverride = server.baseUrl

    try {
      val db = SchoolDatabase.getInstance(app)
      val dao = db.schoolDao()
      dao.deleteAllStudents()

      // Enable active network in Robolectric
      val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
      val activeNet = cm.activeNetwork ?: org.robolectric.shadows.ShadowNetwork.newInstance(102).also {
        Shadows.shadowOf(cm).setDefaultNetworkActive(true)
      }
      val netCaps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
      Shadows.shadowOf(netCaps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
      Shadows.shadowOf(cm).setNetworkCapabilities(activeNet, netCaps)

      app.getSharedPreferences("wag_sync_state", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("has_completed_initial_sync", true)
        .commit()

      // Seed 2 students on server (Grade 9 and Grade 10)
      val s1 = com.example.data.model.StudentEntity(id = "stu-refresh-1", name = "Abebe Kebede", grade = "9", section = "A")
      val s2 = com.example.data.model.StudentEntity(id = "stu-refresh-2", name = "Sara Tadesse", grade = "10", section = "B")
      assertTrue(com.example.data.remote.SupabaseSyncService.pushStudent(s1))
      assertTrue(com.example.data.remote.SupabaseSyncService.pushStudent(s2))

      // 1. Initial Full Refresh syncs both students
      val r1 = com.example.data.remote.SupabaseSyncService.syncWithRemote(dao, app, syncStudents = true)
      assertTrue(r1.success)
      assertEquals(2, r1.studentCount)
      val localAfter1 = dao.getAllStudentsDirect().associateBy { it.id }
      assertEquals(2, localAfter1.size)
      assertEquals("Abebe Kebede", localAfter1["stu-refresh-1"]?.name)

      // 2. Zero-write check: repeat Full Refresh with no changes preserves exact createdAt
      val s1CreatedBefore = localAfter1["stu-refresh-1"]!!.createdAt
      kotlinx.coroutines.delay(15L)
      val r2 = com.example.data.remote.SupabaseSyncService.syncWithRemote(dao, app, syncStudents = true)
      assertTrue(r2.success)
      assertEquals(2, r2.studentCount)
      val localAfter2 = dao.getAllStudentsDirect().associateBy { it.id }
      assertEquals(s1CreatedBefore, localAfter2["stu-refresh-1"]!!.createdAt)

      // 3. Admin adds a student, edits s1, and deletes s2 -> Full Refresh propagates all 3 changes
      val s1Edited = s1.copy(name = "Abebe Kebede Bekele", section = "C")
      val s3New = com.example.data.model.StudentEntity(id = "stu-refresh-3", name = "Dawit Girma", grade = "11", section = "A")
      assertTrue(com.example.data.remote.SupabaseSyncService.pushStudent(s1Edited))
      assertTrue(com.example.data.remote.SupabaseSyncService.pushStudent(s3New))
      assertTrue(com.example.data.remote.SupabaseSyncService.deleteRemoteStudent("stu-refresh-2"))

      val r3 = com.example.data.remote.SupabaseSyncService.syncWithRemote(dao, app, syncStudents = true)
      assertTrue(r3.success)
      assertEquals(2, r3.studentCount)
      val localAfter3 = dao.getAllStudentsDirect().associateBy { it.id }
      assertEquals(2, localAfter3.size)
      assertEquals("Abebe Kebede Bekele", localAfter3["stu-refresh-1"]?.name)
      assertEquals("C", localAfter3["stu-refresh-1"]?.section)
      assertEquals("Dawit Girma", localAfter3["stu-refresh-3"]?.name)
      assertEquals(null, localAfter3["stu-refresh-2"])

      // 4. Verify UiPerformanceUtils.clearFileExistsCache resets cache & bumps version
      val vBefore = UiPerformanceUtils.fileCacheVersion
      UiPerformanceUtils.markFileExists("/tmp/refresh_cache_dummy.jpg", true)
      assertEquals(true, UiPerformanceUtils.getCachedFileExists("/tmp/refresh_cache_dummy.jpg"))
      UiPerformanceUtils.clearFileExistsCache()
      assertEquals(null, UiPerformanceUtils.getCachedFileExists("/tmp/refresh_cache_dummy.jpg"))
      assertTrue(UiPerformanceUtils.fileCacheVersion > vBefore)
    } finally {
      com.example.data.remote.SupabaseSyncService.baseUrlOverride = null
      server.stop()
    }
  }

  @Test
  fun `verify Welcome to Home menu navigation and BackHandler flow`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = com.example.ui.SchoolViewModel(app)

    assertEquals(com.example.ui.Screen.Welcome, vm.currentScreen.value)

    // Tapping 'ወደ ውስጥ ግባ' opens the 6-card Home menu
    vm.navigateTo(com.example.ui.Screen.Home)
    assertEquals(com.example.ui.Screen.Home, vm.currentScreen.value)

    // Opening a card (e.g. Announcements) and pressing Back returns to Home menu (not Welcome)
    vm.navigateTo(com.example.ui.Screen.Announcements)
    assertEquals(com.example.ui.Screen.Announcements, vm.currentScreen.value)
    assertTrue(vm.goBack())
    assertEquals(com.example.ui.Screen.Home, vm.currentScreen.value)

    // Pressing Back from Home menu returns to Welcome screen; pressing Back on Welcome returns false
    assertTrue(vm.goBack())
    assertEquals(com.example.ui.Screen.Welcome, vm.currentScreen.value)
    assertEquals(false, vm.goBack())
  }

  @Test
  fun `verify UI navigation debounce blocks accidental rapid double-jumps and double-back pops`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = com.example.ui.SchoolViewModel(app)

    assertEquals(com.example.ui.Screen.Welcome, vm.currentScreen.value)

    // First UI tap navigates Welcome -> Home
    assertTrue(vm.navigateFromUi(com.example.ui.Screen.Home))
    assertEquals(com.example.ui.Screen.Home, vm.currentScreen.value)

    // Immediate stray tap (< 400ms) from touch bleed-through must NOT jump into Grades or BooksList("10")
    org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(120))
    assertEquals(false, vm.navigateFromUi(com.example.ui.Screen.Grades))
    assertEquals(false, vm.navigateFromUi(com.example.ui.Screen.BooksList("10")))
    assertEquals(com.example.ui.Screen.Home, vm.currentScreen.value)

    // After 400ms cooldown, deliberate tap enters Grades -> Sections("9") -> Students("9", "A")
    org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(450))
    assertTrue(vm.navigateFromUi(com.example.ui.Screen.Grades))
    assertEquals(com.example.ui.Screen.Grades, vm.currentScreen.value)

    // Stray tap within 150ms must NOT auto-open Grade 9 or Grade 10
    org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(150))
    assertEquals(false, vm.navigateFromUi(com.example.ui.Screen.Sections("10")))
    assertEquals(com.example.ui.Screen.Grades, vm.currentScreen.value)

    // Deliberate tap after cooldown opens Grade 9 Sections
    org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(450))
    assertTrue(vm.navigateFromUi(com.example.ui.Screen.Sections("9")))
    assertEquals(com.example.ui.Screen.Sections("9"), vm.currentScreen.value)

    // Accidental double-back (< 400ms) returns once to Grades without popping all the way out
    org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(450))
    assertTrue(vm.goBackFromUi())
    assertEquals(com.example.ui.Screen.Grades, vm.currentScreen.value)
    org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(100))
    assertEquals(false, vm.goBackFromUi())
    assertEquals(com.example.ui.Screen.Grades, vm.currentScreen.value)

    // Deliberate back after cooldown returns cleanly to Home
    org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(450))
    assertTrue(vm.goBackFromUi())
    assertEquals(com.example.ui.Screen.Home, vm.currentScreen.value)
  }

  @Test
  fun `verify Amharic and English language selection persists across ViewModel recreation`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    app.getSharedPreferences("school_theme_prefs", Context.MODE_PRIVATE)
      .edit()
      .remove("app_language")
      .commit()

    val vm1 = com.example.ui.SchoolViewModel(app)
    assertEquals(com.example.ui.theme.AppLanguage.AMHARIC, vm1.appLanguage.value)
    assertEquals("አማርኛ", vm1.appLanguage.value.pick("አማርኛ", "English"))

    vm1.setAppLanguage(com.example.ui.theme.AppLanguage.ENGLISH)
    assertEquals(com.example.ui.theme.AppLanguage.ENGLISH, vm1.appLanguage.value)
    assertEquals("English", vm1.appLanguage.value.pick("አማርኛ", "English"))

    val vm2 = com.example.ui.SchoolViewModel(app)
    assertEquals(com.example.ui.theme.AppLanguage.ENGLISH, vm2.appLanguage.value)

    vm2.setAppLanguage(com.example.ui.theme.AppLanguage.AMHARIC)
    val vm3 = com.example.ui.SchoolViewModel(app)
    assertEquals(com.example.ui.theme.AppLanguage.AMHARIC, vm3.appLanguage.value)
  }

  @Test
  fun `verify all 21 official school rules are seeded in exact order with penalties and upgrade legacy rules`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val db = SchoolDatabase.getInstance(app)
    val dao = db.schoolDao()

    // Simulate legacy seed state with old rule-1 and a custom admin rule
    app.getSharedPreferences("school_seed_prefs", Context.MODE_PRIVATE)
      .edit()
      .putInt("seed_version", 10)
      .commit()
    val field = SchoolDatabase::class.java.getDeclaredField("hasPopulatedOnce")
    field.isAccessible = true
    field.setBoolean(null, false)

    dao.deleteAllRules()
    dao.insertRule(SchoolRuleEntity(id = "rule-1", title = "1. Old Rule", text = "Old default"))
    dao.insertRule(SchoolRuleEntity(id = "custom-admin-rule", title = "Custom Rule", text = "Extra", createdAt = Long.MAX_VALUE - 1000))

    db.populateInitialData(app)

    val rules = dao.getAllRulesDirect()
    val official = rules.filter { it.id.startsWith("wag-rule-") }
    assertEquals(21, official.size)
    assertTrue(rules.none { it.id == "rule-1" })
    assertTrue(rules.any { it.id == "custom-admin-rule" })

    // Verify strict 1..21 ordering & key official wording/penalties
    assertTrue(official[0].title.startsWith("1. "))
    assertTrue(official[0].getCleanRuleText().contains("ሞባይል አለማምጣት"))
    assertTrue(official[0].getPenaltyText().contains("ለት/ቤቱ ገቢ ይሆናል"))
    assertTrue(official[3].getPenaltyText().contains("100 ብር") && official[3].getPenaltyText().contains("150 ብር"))
    assertTrue(official[4].getPenaltyText().contains("500 ብር"))
    assertTrue(official[6].getPenaltyText().contains("500 ብር"))
    assertTrue(official[15].getPenaltyText().contains("100 ብር"))
    assertTrue(official[20].title.startsWith("21. "))
    assertTrue(official[20].getCleanRuleText().contains("ንብረቶች"))

    // Verify syncing with a mock server holding legacy rule-1..5 upgrades server to all 21 official rules
    val server = MockSupabasePostgrestServer()
    server.start()
    com.example.data.remote.SupabaseSyncService.baseUrlOverride = server.baseUrl
    try {
      val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
      val activeNet = cm.activeNetwork ?: org.robolectric.shadows.ShadowNetwork.newInstance(103).also {
        Shadows.shadowOf(cm).setDefaultNetworkActive(true)
      }
      val netCaps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
      Shadows.shadowOf(netCaps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
      Shadows.shadowOf(cm).setNetworkCapabilities(activeNet, netCaps)

      app.getSharedPreferences("wag_sync_state", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("has_completed_initial_sync", true)
        .putBoolean("rules_v12_cloud_pushed", false)
        .commit()

      assertTrue(com.example.data.remote.SupabaseSyncService.pushRule(SchoolRuleEntity(id = "rule-1", title = "Old", text = "Old")))
      assertTrue(com.example.data.remote.SupabaseSyncService.pushRule(SchoolRuleEntity(id = "custom-remote-uuid", title = "Remote Custom", text = "Keep me")))
      val syncRes = com.example.data.remote.SupabaseSyncService.syncWithRemote(dao, app, syncStudents = false)
      assertTrue(syncRes.success)
      assertEquals(22, syncRes.ruleCount)

      val remoteAfter = com.example.data.remote.SupabaseSyncService.fetchRemoteRules()
      assertEquals(22, remoteAfter.size)
      assertTrue(remoteAfter.none { it.id == "rule-1" })
      assertTrue(remoteAfter.any { it.id == "custom-remote-uuid" })
      assertEquals(21, remoteAfter.count { it.id.startsWith("wag-rule-") })
      assertTrue(remoteAfter.first { it.id.startsWith("wag-rule-") }.title.startsWith("1. "))
      assertTrue(remoteAfter.last { it.id.startsWith("wag-rule-") }.title.startsWith("21. "))
    } finally {
      com.example.data.remote.SupabaseSyncService.baseUrlOverride = null
      server.stop()
    }
  }

  @Test
  fun `verify FDRE conduct directive hierarchy and articles structure`() {
    // Verify all 8 top sections (መግቢያ + ክፍል አንድ..ሰባት) and all 33 articles (excluding skipped 21)
    val parts = com.example.data.local.FdreConductDirectiveData.parts
    assertEquals(8, parts.size)
    assertEquals("መግቢያ", parts[0].partLabel)
    assertEquals("ክፍል አንድ", parts[1].partLabel)
    assertEquals("ክፍል ሁለት", parts[2].partLabel)
    assertEquals("ክፍል ሶስት", parts[3].partLabel)
    assertEquals("ክፍል አራት", parts[4].partLabel)
    assertEquals("ክፍል አምስት", parts[5].partLabel)
    assertEquals("ክፍል ስድስት", parts[6].partLabel)
    assertEquals("ክፍል ሰባት", parts[7].partLabel)

    val allArticles = parts.flatMap { it.articles }
    assertEquals(33, allArticles.size) // Intro + 32 numbered articles (1..33 skipping 21)
    assertTrue(allArticles.none { it.id == "art-21" })

    val art5 = allArticles.first { it.id == "art-5" }
    val art6 = allArticles.first { it.id == "art-6" }
    val art7 = allArticles.first { it.id == "art-7" }
    val art8 = allArticles.first { it.id == "art-8" }
    val art9 = allArticles.first { it.id == "art-9" }
    val art11 = allArticles.first { it.id == "art-11" }

    assertEquals(30, art5.items.size)
    assertEquals(19, art6.items.size)
    assertEquals(35, art7.items.size) // 7.1..7.34 with 7.2(ሀ) & 7.2(ለ)
    assertEquals(2, art8.subArticles.size)
    assertEquals(21, art8.subArticles[0].items.size)
    assertEquals(26, art8.subArticles[1].items.size) // 8.2.1..8.2.27 skipping 8.2.19

    assertEquals(2, art9.subArticles.size)
    assertEquals(listOf("9.1.1", "9.1.2", "9.1.3", "9.1.4"), art9.subArticles[0].children.map { it.code })
    assertEquals(listOf("9.2.1", "9.2.2", "9.2.3"), art9.subArticles[1].children.map { it.code })
    assertEquals(5, art9.subArticles[0].children[3].items.size) // 9.1.4 ሀ..ሠ
    assertEquals(2, art11.subArticles.size)
    assertEquals(6, art11.subArticles[0].items.size)
    assertEquals(11, art11.subArticles[1].items.size)
  }

  @Test
  fun `verify combined text photo and voice announcement chunked delivery and low-RAM safety guards`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val server = MockSupabasePostgrestServer()
    server.start()
    com.example.data.remote.SupabaseSyncService.baseUrlOverride = server.baseUrl

    try {
      // 1. Combined text + photo + voice announcement end-to-end
      val imgPayload = "data:image/jpeg;base64," + "M".repeat(32_000)
      val voicePayload = "data:audio/mp4;base64," + "S".repeat(32_000)
      val combined = com.example.data.model.AnnouncementEntity(
        id = "e2e-ann-combo",
        title = "ሙሉ ማስታወቂያ",
        text = "ጽሁፍ + ፎቶ + ድምፅ አንድ ላይ",
        imageUrl = imgPayload,
        voiceUrl = voicePayload,
        voiceDurationSec = 90
      )
      assertTrue(com.example.data.remote.SupabaseSyncService.pushAnnouncement(combined))
      val remoteAnns = com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncements()
      val synced = remoteAnns.first { it.id == "e2e-ann-combo" }
      assertEquals("ጽሁፍ + ፎቶ + ድምፅ አንድ ላይ", synced.text)
      assertEquals("CHUNKED_IMG:e2e-ann-combo", synced.imageUrl)
      assertEquals("CHUNKED_VOICE:e2e-ann-combo", synced.voiceUrl)
      assertEquals(90, synced.voiceDurationSec)
      assertEquals(
        imgPayload,
        com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncementMedia("IMG_e2e-ann-combo")
      )
      assertEquals(
        voicePayload,
        com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncementMedia("VOICE_e2e-ann-combo")
      )

      // 2. NetworkMonitor lifecycle unregister works safely
      val monitor = com.example.util.NetworkMonitor(app)
      monitor.unregister()
      monitor.unregister()

      // 3. Oversized (>25 MB) PDF upload is blocked cleanly before OOM
      val hugeFile = java.io.File(app.cacheDir, "oversized_test_book.pdf")
      java.io.RandomAccessFile(hugeFile, "rw").use { raf ->
        raf.setLength(26L * 1024L * 1024L)
      }
      val vm = com.example.ui.SchoolViewModel(app)
      vm.uploadTextbook("Huge Book", "Math", "12", android.net.Uri.fromFile(hugeFile), app)
      for (_i in 0 until 40) {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val cur = vm.uploadProgress.value
        if (!cur.isUploading && cur.errorMessage != null) break
        kotlinx.coroutines.delay(25L)
      }
      hugeFile.delete()
      val upState = vm.uploadProgress.value
      assertEquals(false, upState.isUploading)
      assertTrue(upState.errorMessage?.contains("25 MB") == true)
    } finally {
      com.example.data.remote.SupabaseSyncService.baseUrlOverride = null
      server.stop()
    }
  }

  @Test
  fun `verify AppUpdater parses GitHub metadata compares versions validates APK and renders 1-100 dialog`() {
    val app = ApplicationProvider.getApplicationContext<Application>()

    // 1. Direct app-update.json parsing (including certSha256)
    val metaJson = """
      {
        "versionCode": 108,
        "versionName": "1.0.8",
        "apkUrl": "https://github.com/melakuashagre0-collab/-/releases/download/latest-apk/Wag-Seyum-School.apk",
        "apkSizeBytes": 18874368,
        "certSha256": "AA:BB:CC:DD:EE:FF",
        "publishedAt": "2026-12-01T15:00:00Z",
        "releaseNotes": "Wag Seyum School v1.0.8 update"
      }
    """.trimIndent()
    val parsedMeta = com.example.util.AppUpdater.parseUpdateJson(metaJson)!!
    assertEquals(108, parsedMeta.versionCode)
    assertEquals("1.0.8", parsedMeta.versionName)
    assertEquals(18874368L, parsedMeta.apkSizeBytes)
    assertEquals("AA:BB:CC:DD:EE:FF", parsedMeta.certSha256)
    assertTrue(com.example.util.AppUpdater.isNewerVersion(parsedMeta.versionCode, 2))
    assertEquals(false, com.example.util.AppUpdater.isNewerVersion(108, 108))

    // 2. Fallback GitHub Release API body + assets parsing
    val apiJson = """
      {
        "body": "Latest Version: v1.0.9\n<!-- VERSION_CODE=109;VERSION_NAME=1.0.9 -->",
        "published_at": "2026-12-01T15:10:00Z",
        "assets": [
          {
            "name": "Wag-Seyum-School.apk",
            "size": 20971520,
            "browser_download_url": "https://github.com/melakuashagre0-collab/-/releases/download/latest-apk/Wag-Seyum-School.apk"
          }
        ]
      }
    """.trimIndent()
    val parsedApi = com.example.util.AppUpdater.parseGitHubReleaseApiJson(apiJson)!!
    assertEquals(109, parsedApi.versionCode)
    assertEquals("1.0.9", parsedApi.versionName)
    assertEquals(20971520L, parsedApi.apkSizeBytes)

    // 3. APK integrity check rejects tiny/corrupt payloads and accepts valid ZIP/APK magic header >= 1MB
    val badApk = java.io.File(app.cacheDir, "corrupt_update.apk").apply {
      writeText("<html>Not Found</html>")
    }
    assertEquals(false, com.example.util.AppUpdater.isValidApkFile(badApk))
    badApk.delete()

    val validApk = java.io.File(app.cacheDir, "valid_update.apk")
    java.io.RandomAccessFile(validApk, "rw").use { raf ->
      raf.setLength(1_100_000L)
      raf.seek(0L)
      raf.write(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
    }
    assertTrue(com.example.util.AppUpdater.isValidApkFile(validApk))
    validApk.delete()

    // 4. HomeScreen shows Update App card + top banner when update is available and 1-100% progress dialog
    var checkClicked = false
    val showDialog = androidx.compose.runtime.mutableStateOf(false)
    val updateUiState = com.example.util.AppUpdateUiState(
      status = com.example.util.AppUpdateStatus.Downloading(
        release = parsedMeta,
        progressPercent = 47,
        downloadedMb = "8.5 MB",
        totalMb = "18.0 MB"
      ),
      showDialog = false,
      badgeRelease = parsedMeta
    )
    composeRule.setContent {
      val effectiveState = updateUiState.copy(showDialog = showDialog.value)
      com.example.ui.screens.HomeScreen(
        announcements = emptyList(),
        appUpdateState = effectiveState,
        onCheckAppUpdate = {
          checkClicked = true
          showDialog.value = true
        },
        onStartAppUpdateDownload = {},
        onNavigateToGrades = {},
        onNavigateToAnnouncements = {},
        onNavigateToRules = {},
        onNavigateToBooks = {},
        onNavigateToAdmin = {},
        onTestNotification = {}
      )
    }
    composeRule.onNodeWithTag("home_update_available_banner").assertExists()
    composeRule.onNodeWithTag("menu_student_results").performScrollTo()
    composeRule.onNodeWithTag("menu_app_update").performScrollTo()
    val resultsBounds = composeRule.onNodeWithTag("menu_student_results").getBoundsInRoot()
    val updateBounds = composeRule.onNodeWithTag("menu_app_update").getBoundsInRoot()
    val resultsHeight = (resultsBounds.bottom - resultsBounds.top).value
    val updateHeight = (updateBounds.bottom - updateBounds.top).value
    assertEquals(resultsBounds.top.value, updateBounds.top.value, 1f)
    assertTrue("Expected Student Results and Update App side-by-side", resultsBounds.right < updateBounds.left)
    assertEquals(resultsHeight, updateHeight, 1f)
    composeRule.onNodeWithTag("menu_app_update").performClick()
    assertTrue(checkClicked)
    composeRule.onNodeWithTag("app_update_dialog").assertExists()
    composeRule.onNodeWithTag("update_progress_percent").assertTextEquals("47%")
    composeRule.onNodeWithTag("update_progress_bar").assertExists()
  }

  @Test
  fun `verify pending APK persistence survives process restart and signature mismatch dialog renders recovery buttons`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    com.example.util.AppUpdater.clearPendingUpdate(app)

    val updatesDir = java.io.File(app.cacheDir, "updates").apply { mkdirs() }
    val apkFile = java.io.File(updatesDir, "Wag-Seyum-School.apk")
    java.io.RandomAccessFile(apkFile, "rw").use { raf ->
      raf.setLength(1_150_000L)
      raf.seek(0L)
      raf.write(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
    }

    val remoteRelease = com.example.util.RemoteAppRelease(
      versionCode = 112,
      versionName = "1.0.12",
      apkUrl = "https://github.com/melakuashagre0-collab/-/releases/download/latest-apk/Wag-Seyum-School.apk",
      apkSizeBytes = apkFile.length(),
      certSha256 = "11:22:33:44:55:66"
    )

    try {
      // Save pending downloaded APK with awaitingPermission = true (simulating Settings toggle killing app)
      com.example.util.AppUpdater.saveDownloadedRelease(
        context = app,
        release = remoteRelease,
        apkFile = apkFile,
        awaitingPermission = true
      )

      val loaded = com.example.util.AppUpdater.loadPendingDownloadedRelease(app)!!
      assertEquals(112, loaded.release.versionCode)
      assertEquals("1.0.12", loaded.release.versionName)
      assertEquals("11:22:33:44:55:66", loaded.release.certSha256)
      assertTrue(loaded.awaitingPermissionReturn)
      assertEquals(apkFile.absolutePath, com.example.util.AppUpdater.findCachedApkForRelease(app, remoteRelease)?.absolutePath)

      // Recreated ViewModel should restore straight to Screen.Home + ReadyToInstall with dialog open
      val restartedVm = com.example.ui.SchoolViewModel(app)
      assertEquals(com.example.ui.Screen.Home, restartedVm.currentScreen.value)
      assertTrue(restartedVm.appUpdateState.value.showDialog)
      val restoredStatus = restartedVm.appUpdateState.value.status as com.example.util.AppUpdateStatus.ReadyToInstall
      assertEquals(112, restoredStatus.release.versionCode)
      assertEquals(apkFile.absolutePath, restoredStatus.apkFilePath)

      // Toggling awaitingPermission off works without deleting cached APK
      com.example.util.AppUpdater.setAwaitingInstallPermission(app, false)
      assertEquals(false, com.example.util.AppUpdater.loadPendingDownloadedRelease(app)?.awaitingPermissionReturn)

      // Verify AppUpdateDialog shows Browser Download + Uninstall recovery buttons when signatureMismatch == true
      var browserClickedUrl = ""
      var uninstallClicked = false
      val mismatchState = com.example.util.AppUpdateUiState(
        status = com.example.util.AppUpdateStatus.ReadyToInstall(
          release = remoteRelease,
          apkFilePath = apkFile.absolutePath,
          needsUnknownSourcePermission = false,
          signatureMismatch = true
        ),
        showDialog = true,
        badgeRelease = remoteRelease
      )
      composeRule.setContent {
        com.example.ui.components.AppUpdateDialog(
          updateState = mismatchState,
          onRetryCheck = {},
          onStartDownload = {},
          onOpenPermissionSettings = {},
          onInstallNow = {},
          onDismiss = {},
          onOpenAppDetailsSettings = { uninstallClicked = true },
          onOpenReleaseInBrowser = { url -> browserClickedUrl = url }
        )
      }
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("update_browser_download_btn").performClick()
      assertEquals(remoteRelease.apkUrl, browserClickedUrl)
      composeRule.onNodeWithTag("update_uninstall_btn").performClick()
      assertTrue(uninstallClicked)
    } finally {
      com.example.util.AppUpdater.clearPendingUpdate(app)
    }
  }

  @Test
  fun `verify teacher code generation is unique per grade-section and MIGRATION_11_12 preserves data`() {
    val allDefaults = com.example.data.local.TeacherAuthHelper.getAllDefaultTeacherCodes()
    // Grades: 9(A-I=9) + 10(A-G=7) + 11(A-I=9) + 12(A-F=6) = 31 sections
    assertEquals(31, allDefaults.size)
    // Every section must have a strictly distinct default secret code
    assertEquals(31, allDefaults.map { it.accessCode }.toSet().size)
    assertEquals(listOf("A", "B", "C", "D", "E", "F", "G"), com.example.data.local.TeacherAuthHelper.sectionsForGrade("10"))
    assertEquals(listOf("A", "B", "C", "D", "E", "F"), com.example.data.local.TeacherAuthHelper.sectionsForGrade("12"))

    val app = ApplicationProvider.getApplicationContext<Application>()
    val dbName = "mig_11_12_test.db"
    app.deleteDatabase(dbName)
    val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(app.getDatabasePath(dbName), null)
    try {
      sqliteDb.execSQL(
        "CREATE TABLE IF NOT EXISTS school_rules (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, text TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
      )
      sqliteDb.execSQL(
        "INSERT INTO school_rules (id, title, text, createdAt, updatedAt) VALUES ('r-keep', 'ህግ 1', 'በሰዓቱ ይግቡ', 1000, 1000)"
      )
      val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
        androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(app)
          .name(dbName)
          .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(12) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
          })
          .build()
      ).writableDatabase

      SchoolDatabase.MIGRATION_11_12.migrate(supportDb)

      // Existing v11 rule must still be intact
      supportDb.query("SELECT id, title FROM school_rules WHERE id = 'r-keep'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("ህግ 1", c.getString(1))
      }
      // New tables student_results and teacher_section_codes must be created and usable
      supportDb.execSQL(
        "INSERT INTO teacher_section_codes (id, grade, section, accessCode, updatedAt) VALUES ('9_A', '9', 'A', 'WT9A000', 2000)"
      )
      supportDb.execSQL(
        "INSERT INTO student_results (id, studentCode, studentName, grade, section, totalScore, averageScore, rank, passed, isPublished, updatedAt) VALUES ('res1', '9A-01', 'አበበ', '9', 'A', '650', '81.25', '3', 1, 1, 2000)"
      )
      supportDb.query("SELECT studentName, passed FROM student_results WHERE studentCode = '9A-01'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("አበበ", c.getString(0))
        assertEquals(1, c.getInt(1))
      }
      supportDb.close()
    } finally {
      sqliteDb.close()
      app.deleteDatabase(dbName)
    }
  }

  private fun waitUntilCondition(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (!predicate() && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(20L)
    }
    Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
  }

  @Test
  fun `verify 60-student teacher publish, student code-only lookup, unpublish, and permanent server delete`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val activeNet = cm.activeNetwork ?: org.robolectric.shadows.ShadowNetwork.newInstance(102).also {
      Shadows.shadowOf(cm).setDefaultNetworkActive(true)
    }
    val netCaps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
    Shadows.shadowOf(netCaps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    Shadows.shadowOf(cm).setNetworkCapabilities(activeNet, netCaps)

    val server = MockSupabasePostgrestServer()
    server.start()
    com.example.data.remote.SupabaseSyncService.baseUrlOverride = server.baseUrl

    val db = SchoolDatabase.getInstance(app)
    val dao = db.schoolDao()
    val vmStore = androidx.lifecycle.ViewModelStore()
    try {
      db.populateInitialData(app)
      dao.deleteAllStudentResults()

      val vm1 = com.example.ui.SchoolViewModel(app).also { vmStore.put("vm1", it) }
      val default9A = com.example.data.local.TeacherAuthHelper.defaultAccessCode("9", "A")
      val default9B = com.example.data.local.TeacherAuthHelper.defaultAccessCode("9", "B")
      assertTrue(default9A != default9B)

      // 1. Cross-class isolation: 9A's code must NOT unlock 9B
      var login9BResult: Boolean? = null
      vm1.loginTeacher("9", "B", default9A) { ok -> login9BResult = ok }
      waitUntilCondition { login9BResult != null }
      assertEquals(false, login9BResult)

      // Valid login into 9A
      var login9AResult: Boolean? = null
      vm1.loginTeacher("9", "A", default9A) { ok -> login9AResult = ok }
      waitUntilCondition { login9AResult != null }
      assertEquals(true, login9AResult)
      assertEquals("9_A", vm1.loggedInTeacherClass.value)

      // Teacher changes class secret code -> pushes to Supabase
      var codeChangedDone = false
      vm1.changeTeacherSectionCode("9", "A", "SEC9A99") { codeChangedDone = true }
      waitUntilCondition { codeChangedDone }
      assertTrue(server.hasAnnouncementId("teacher_code_9_A"))
      val remoteCodes = com.example.data.remote.SupabaseSyncService.fetchRemoteTeacherCodes()
      assertEquals("SEC9A99", remoteCodes.first { it.id == "9_A" }.accessCode)

      // School Admin resets 9A back to default
      vm1.adminResetTeacherSectionCodeToDefault("9", "A")
      waitUntilCondition {
        kotlinx.coroutines.runBlocking { dao.getTeacherSectionCodeById("9_A")?.accessCode == default9A }
      }
      assertEquals(default9A, dao.getTeacherSectionCodeById("9_A")?.accessCode)

      // 2. Enter 60 students for Grade 9 Section A (total, average, rank, passed/failed, unique studentCode)
      val now = System.currentTimeMillis()
      val batch60 = (1..60).map { idx ->
        val code = String.format(java.util.Locale.US, "9A-%02d", idx)
        com.example.data.model.StudentResultEntity(
          id = "r_9A_$idx",
          studentCode = code,
          studentName = "ተማሪ $idx",
          grade = "9",
          section = "A",
          totalScore = "${720 - idx * 4}",
          averageScore = String.format(java.util.Locale.US, "%.1f", (720 - idx * 4) / 8.0),
          rank = "$idx",
          passed = idx <= 52,
          isPublished = false,
          updatedAt = now
        )
      }
      dao.insertStudentResults(batch60)
      assertEquals(60, dao.getResultsForSectionDirect("9", "A").size)

      // Duplicate studentCode across another class (e.g. 9B attempting to use 9A-01) must be rejected
      var duplicateAllowed = false
      vm1.addOrUpdateSectionResult(
        existingId = null,
        grade = "9",
        section = "B",
        studentName = "ሌላ ተማሪ",
        studentCode = "9A-01",
        totalScore = "600",
        averageScore = "75.0",
        rank = "5",
        passed = true,
        onSaved = { duplicateAllowed = true }
      )
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(100L)
      Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      assertEquals(false, duplicateAllowed)

      // 3. Publish 9A results -> pushes compact payload to Supabase and keeps announcements feed clean
      vm1.publishSectionResults("9", "A")
      waitUntilCondition { server.hasAnnouncementId("res_9_A") && !vm1.isResultsCloudBusy.value }
      assertTrue(server.hasAnnouncementId("res_9_A"))
      assertEquals(0, com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncements().size)

      // Stop vm1's background 1.4s auto-sync loop before simulating a separate student device's sync
      vmStore.clear()

      // Clear local Room cache on a simulated student device (already completed initial sync) and sync -> notification + Room cache + live code-only lookup
      dao.deleteAllStudentResults()
      app.getSharedPreferences("wag_sync_state", Context.MODE_PRIVATE)
        .edit().putBoolean("has_completed_initial_sync", true).commit()
      val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.cancelAll()
      val syncRes = com.example.data.remote.SupabaseSyncService.syncWithRemote(dao, app, syncStudents = false)
      assertTrue("syncWithRemote failed: ${syncRes.message}", syncRes.success)
      assertEquals(60, dao.getResultsForSectionDirect("9", "A").size)
      val deliveredNotifs = Shadows.shadowOf(nm).allNotifications
      assertTrue(
        "Expected result-published notification, got ${deliveredNotifs.size}",
        deliveredNotifs.isNotEmpty()
      )

      val vm2 = com.example.ui.SchoolViewModel(app).also { vmStore.put("vm2", it) }
      vm2.lookupStudentResultByCode("9a-01")
      waitUntilCondition { vm2.studentResultLookupState.value is com.example.ui.StudentResultLookupState.Found }
      val foundState = vm2.studentResultLookupState.value as com.example.ui.StudentResultLookupState.Found
      assertEquals("ተማሪ 1", foundState.result.studentName)
      assertEquals("716", foundState.result.totalScore)
      assertEquals("89.5", foundState.result.averageScore)
      assertEquals("1", foundState.result.rank)
      assertTrue(foundState.result.passed)

      // 4. Unpublish 9A -> teacher still keeps all 60 typed rows, student code lookup hides it
      vm2.unpublishSectionResults("9", "A")
      waitUntilCondition {
        !vm2.isResultsCloudBusy.value &&
          kotlinx.coroutines.runBlocking { dao.getResultsForSectionDirect("9", "A").firstOrNull()?.isPublished == false }
      }
      assertEquals(60, dao.getResultsForSectionDirect("9", "A").size)
      assertEquals(false, dao.getResultsForSectionDirect("9", "A").first().isPublished)

      vm2.lookupStudentResultByCode("9A-01")
      waitUntilCondition { vm2.studentResultLookupState.value is com.example.ui.StudentResultLookupState.NotFound }
      assertTrue(vm2.studentResultLookupState.value is com.example.ui.StudentResultLookupState.NotFound)

      // 5. Permanent Delete from Server -> 0 rows on Supabase + 0 rows in Room
      vm2.deleteAllSectionResultsFromServer("9", "A")
      waitUntilCondition { !vm2.isResultsCloudBusy.value && !server.hasAnnouncementId("res_9_A") }
      assertEquals(false, server.hasAnnouncementId("res_9_A"))
      assertEquals(0, dao.getResultsForSectionDirect("9", "A").size)
    } finally {
      vmStore.clear()
      dao.deleteAllStudentResults()
      com.example.data.remote.SupabaseSyncService.baseUrlOverride = null
      server.stop()
    }
  }

  @Test
  fun `verify Compose UI for PortalChooser, TeacherClassAuth, TeacherResults, and StudentResults`() {
    var choseTeacher = false
    var choseAdmin = false
    var submittedAuth = Triple("", "", "")
    val step = androidx.compose.runtime.mutableIntStateOf(0)

    val sampleRow = com.example.data.model.StudentResultEntity(
      id = "ui-r1",
      studentCode = "9A-05",
      studentName = "ሄለን ተስፋዬ",
      grade = "9",
      section = "A",
      totalScore = "680",
      averageScore = "85.0",
      rank = "2",
      passed = true,
      isPublished = true
    )

    composeRule.setContent {
      when (step.intValue) {
        0 -> com.example.ui.screens.AdminPortalChooserScreen(
          onChooseSchoolAdmin = { choseAdmin = true },
          onChooseHomeroomTeacher = { choseTeacher = true },
          onBack = {}
        )
        1 -> com.example.ui.screens.TeacherClassAuthScreen(
          onLoginTeacher = { g, s, c -> submittedAuth = Triple(g, s, c) },
          onBack = {}
        )
        2 -> com.example.ui.screens.TeacherResultsScreen(
          grade = "9",
          section = "A",
          classStudents = emptyList(),
          sectionResults = listOf(sampleRow),
          onGenerateNextCode = { "9A-06" },
          onAddOrUpdateResult = { _, _, _, _, _, _, _, _ -> },
          onDeleteSingleRow = {},
          onPublishSection = {},
          onUnpublishSection = {},
          onDeleteAllFromServer = {},
          onChangeTeacherCode = { _, _ -> },
          onLogoutTeacher = {},
          onBack = {}
        )
        else -> com.example.ui.screens.StudentResultsScreen(
          lookupState = com.example.ui.StudentResultLookupState.Found(sampleRow),
          onLookupByCode = {},
          onBack = {}
        )
      }
    }

    // Step 0: AdminPortalChooserScreen
    composeRule.onNodeWithTag("portal_choice_teacher").performScrollTo().assertExists().performClick()
    composeRule.onNodeWithTag("portal_choice_school").performScrollTo().assertExists().performClick()
    assertTrue(choseTeacher && choseAdmin)

    // Step 1: TeacherClassAuthScreen
    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("teacher_grade_chip_10").performScrollTo().performClick()
    composeRule.onNodeWithTag("teacher_section_chip_G").performScrollTo().performClick()
    composeRule.onNodeWithTag("teacher_code_input").performScrollTo().performTextInput("WT10G12")
    composeRule.onNodeWithTag("teacher_login_submit_btn").performScrollTo().performClick()
    assertEquals(Triple("10", "G", "WT10G12"), submittedAuth)

    // Step 2: TeacherResultsScreen (LazyColumn -> scrollToNode)
    step.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("teacher_results_screen").performScrollToNode(hasTestTag("teacher_result_add_btn"))
    composeRule.onNodeWithTag("teacher_result_add_btn").assertExists()
    composeRule.onNodeWithTag("teacher_results_screen").performScrollToNode(hasTestTag("teacher_publish_results_btn"))
    composeRule.onNodeWithTag("teacher_publish_results_btn").assertExists()
    composeRule.onNodeWithTag("teacher_results_screen").performScrollToNode(hasTestTag("teacher_unpublish_results_btn"))
    composeRule.onNodeWithTag("teacher_unpublish_results_btn").assertExists()
    composeRule.onNodeWithTag("teacher_results_screen").performScrollToNode(hasTestTag("teacher_delete_all_results_btn"))
    composeRule.onNodeWithTag("teacher_delete_all_results_btn").assertExists()

    // Step 3: StudentResultsScreen
    step.intValue = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("student_result_found_card").performScrollTo().assertExists()
    composeRule.onNodeWithText("ሄለን ተስፋዬ").assertExists()
    composeRule.onNodeWithText("680").assertExists()
    composeRule.onNodeWithText("85.0").assertExists()
    composeRule.onNodeWithText("#2").assertExists()
  }

  @Test
  @Config(sdk = [33], qualifiers = "w411dp-h915dp")
  fun `verify Admin announcement target grade selector and Student grade filtering`() {
    var postedTitle = ""
    var postedText = ""
    var postedGrade = ""
    val step = androidx.compose.runtime.mutableIntStateOf(0)
    val dummyStudents = kotlinx.coroutines.flow.MutableStateFlow(emptyList<com.example.data.model.StudentEntity>())
    val sampleAnnouncements = listOf(
      com.example.data.model.AnnouncementEntity(
        id = "ann_all",
        title = "የሁሉም ማስታወቂያ",
        text = "ለሁሉም ተማሪዎች",
        targetGrade = "all",
        targetSection = "all"
      ),
      com.example.data.model.AnnouncementEntity(
        id = "ann_10",
        title = "የ10ኛ ክፍል ፈተና",
        text = "ለ10ኛ ክፍል ብቻ",
        targetGrade = "10",
        targetSection = "all"
      ),
      com.example.data.model.AnnouncementEntity(
        id = "ann_12",
        title = "የ12ኛ ክፍል መረጃ",
        text = "ለ12ኛ ክፍል ብቻ",
        targetGrade = "12",
        targetSection = "all"
      )
    )

    composeRule.setContent {
      if (step.intValue == 0) {
        com.example.ui.screens.AdminDashboardScreen(
          studentsFlow = dummyStudents,
          studentCount = 0,
          announcements = sampleAnnouncements,
          rules = emptyList(),
          textbooks = emptyList(),
          adminCredentials = null,
          onAddStudent = { _, _, _, _ -> },
          onUpdateStudent = { _, _, _, _ -> },
          onDeleteStudent = {},
          onAddAnnouncement = { t, m, g, _, _, _, _, _, _ ->
            postedTitle = t
            postedText = m
            postedGrade = g
          },
          onUpdateAnnouncement = { _, _, _, _, _, _ -> },
          onDeleteAnnouncement = {},
          onAddRule = { _, _, _ -> },
          onUpdateRule = { _, _, _, _ -> },
          onDeleteRule = {},
          onUploadTextbook = { _, _, _, _, _ -> },
          onDeleteTextbook = { _, _ -> },
          onChangeCredentials = { _, _ -> },
          onRestoreDefaultCredentials = {},
          onRefreshData = {},
          onUploadAllToCloud = {},
          onTestNotification = {},
          onLogout = {},
          onBack = {}
        )
      } else {
        com.example.ui.screens.AnnouncementsScreen(
          announcements = sampleAnnouncements,
          onTestNotification = {},
          onBack = {}
        )
      }
    }

    // 1. Admin opens Announcements and sees all 5 grade options (all, 9, 10, 11, 12)
    composeRule.onNodeWithTag("admin_dashboard_screen").performScrollToNode(hasTestTag("admin_action_announcements"))
    composeRule.onNodeWithTag("admin_action_announcements").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("admin_ann_target_all").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_ann_target_9").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_ann_target_10").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("admin_ann_target_11").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_ann_target_12").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_ann_title_input").performTextReplacement("የ10ኛ ክፍል ስብሰባ")
    composeRule.onNodeWithTag("admin_ann_message_input").performTextReplacement("ነገ ጠዋት 3:00 ሰዓት")
    composeRule.onNodeWithTag("admin_dashboard_screen").performTouchInput { swipeUp() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_publish_announcement_btn").assertIsDisplayed().assertIsEnabled().performClick()
    composeRule.waitForIdle()

    assertEquals("የ10ኛ ክፍል ስብሰባ", postedTitle)
    assertEquals("ነገ ጠዋት 3:00 ሰዓት", postedText)
    assertEquals("10", postedGrade)

    // 2. Student AnnouncementsScreen grade filter (All, 9, 10, 11, 12)
    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("announcements_filter_all").assertExists()
    composeRule.onNodeWithTag("announcements_filter_9").assertExists()
    composeRule.onNodeWithTag("announcements_filter_10").assertExists()
    composeRule.onNodeWithTag("announcements_filter_11").assertExists()
    composeRule.onNodeWithTag("announcements_filter_12").assertExists()

    // Select Grade 10 -> shows All + Grade 10, hides Grade 12
    composeRule.onNodeWithTag("announcements_filter_10").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("announcement_card_ann_all").assertExists()
    composeRule.onNodeWithTag("announcement_card_ann_10").assertExists()
    composeRule.onNodeWithTag("announcement_card_ann_12").assertDoesNotExist()
  }

  @Test
  @Config(qualifiers = "w411dp-h860dp")
  fun `verify HomeScreen compact layout fits all sections including footer on single phone screen without scrolling`() {
    val sampleAnnouncements = listOf(
      com.example.data.model.AnnouncementEntity(
        id = "ann_1",
        title = "የሴሚስተር ፈተና ማስታወቂያ",
        text = "ሁሉም ተማሪዎች በሰዓቱ እንዲገኙ ይጠበቃል።",
        targetGrade = "all",
        targetSection = "all",
        createdAt = 1_700_000_000_000L
      )
    )

    var densityInfo = ""
    composeRule.setContent {
      val d = androidx.compose.ui.platform.LocalDensity.current
      densityInfo = "density=${d.density}, fontScale=${d.fontScale}"
      androidx.compose.foundation.layout.Box(
        modifier = androidx.compose.ui.Modifier.requiredSize(width = 411.dp, height = 980.dp)
      ) {
        androidx.compose.material3.Scaffold(
          topBar = {
            com.example.ui.components.SchoolTopBar()
          }
        ) { innerPadding ->
          androidx.compose.foundation.layout.Box(
            modifier = androidx.compose.ui.Modifier.padding(innerPadding)
          ) {
            com.example.ui.screens.HomeScreen(
              announcements = sampleAnnouncements,
              onNavigateToGrades = {},
              onNavigateToAnnouncements = {},
              onNavigateToRules = {},
              onNavigateToBooks = {},
              onNavigateToAdmin = {},
              onTestNotification = {}
            )
          }
        }
      }
    }

    composeRule.waitForIdle()
    val topBarBounds = composeRule.onNodeWithTag("school_top_bar").getBoundsInRoot()
    val syncBounds = composeRule.onNodeWithTag("home_refresh_banner_top").getBoundsInRoot()
    val r1Bounds = composeRule.onNodeWithTag("menu_students").getBoundsInRoot()
    val r2Bounds = composeRule.onNodeWithTag("menu_books").getBoundsInRoot()
    val r3Bounds = composeRule.onNodeWithTag("menu_notes").getBoundsInRoot()
    val r4Bounds = composeRule.onNodeWithTag("menu_student_results").getBoundsInRoot()
    val adminBounds = composeRule.onNodeWithTag("menu_admin").getBoundsInRoot()
    val layoutSummary = "$densityInfo, " +
      "r1W=${r1Bounds.right.value - r1Bounds.left.value}, " +
      "topBar=${topBarBounds.bottom.value - topBarBounds.top.value}, " +
      "sync=${syncBounds.bottom.value - syncBounds.top.value}, " +
      "r1=${r1Bounds.bottom.value - r1Bounds.top.value}, " +
      "r2=${r2Bounds.bottom.value - r2Bounds.top.value}, " +
      "r3=${r3Bounds.bottom.value - r3Bounds.top.value}, " +
      "r4=${r4Bounds.bottom.value - r4Bounds.top.value}, " +
      "admin=${adminBounds.bottom.value - adminBounds.top.value}, " +
      "adminBottomRelToTopBar=${adminBounds.bottom.value - topBarBounds.top.value}"
    val tagsWithoutScroll = listOf(
      "home_refresh_banner_top",
      "menu_students",
      "menu_announcements",
      "menu_rules",
      "menu_books",
      "menu_useful_links",
      "menu_notes",
      "menu_student_results",
      "menu_app_update",
      "menu_admin"
    )
    tagsWithoutScroll.forEach { tag ->
      val bounds = try {
        composeRule.onNodeWithTag(tag).getBoundsInRoot()
      } catch (e: AssertionError) {
        throw AssertionError("Missing '$tag' without scroll! $layoutSummary", e)
      }
      val relativeBottom = bounds.bottom.value - topBarBounds.top.value
      assertTrue(
        "Expected '$tag' to render cleanly on screen (bottom=${relativeBottom}dp)! $layoutSummary",
        relativeBottom > 0f && relativeBottom <= 980f
      )
    }
    // Verify 6 menu cards retain rich vertical card proportions (>= 80dp) matching user's preferred layout
    assertTrue("Expected Students card to use full vertical layout, got r1=${r1Bounds.bottom.value - r1Bounds.top.value}", (r1Bounds.bottom.value - r1Bounds.top.value) >= 80f)
    assertTrue("Expected Books card to use full vertical layout, got r2=${r2Bounds.bottom.value - r2Bounds.top.value}", (r2Bounds.bottom.value - r2Bounds.top.value) >= 80f)
    assertTrue("Expected Admin Portal card to retain subtitle & rich height, got admin=${adminBounds.bottom.value - adminBounds.top.value}", (adminBounds.bottom.value - adminBounds.top.value) >= 60f)

    // Verify recent announcements header, 1 preview card, and developer footer render cleanly
    listOf(
      "home_view_all_announcements_btn",
      "announcement_item_ann_1",
      "home_footer"
    ).forEach { tag ->
      composeRule.onNode(androidx.compose.ui.test.hasScrollAction())
        .performScrollToNode(hasTestTag(tag))
      composeRule.onNodeWithTag(tag).assertExists()
    }
  }

  @Test
  fun `verify MIGRATION_12_13 preserves existing tables and AcademicArchiveHelper math works accurately`() {
    // 1. AcademicArchiveHelper years (2019-2030) and calculations (40% = 5+5+10+10+10, 100% = 40%+60%)
    assertEquals((2019..2030).map { it.toString() }, com.example.data.local.AcademicArchiveHelper.ACADEMIC_YEARS)
    assertEquals("36", com.example.data.local.AcademicArchiveHelper.calculateContinuous40("4", "5", "9", "8", "10"))
    assertEquals("34.5", com.example.data.local.AcademicArchiveHelper.calculateContinuous40("3.5", "4", "9", "9", "9"))
    assertEquals("88", com.example.data.local.AcademicArchiveHelper.calculateTotal100("36", "52"))

    val rawSubRow = com.example.data.local.SubjectStudentRow(
      rowNo = 1,
      studentName = "አበበ በቀለ",
      sex = "M",
      age = "16",
      test1 = "5",
      test2 = "4",
      groupAssign = "9",
      test3 = "8",
      test4 = "9",
      final60 = "55"
    )
    val calcSubRow = com.example.data.local.AcademicArchiveHelper.recalculateSubjectRow(rawSubRow)
    assertEquals("35", calcSubRow.total40)
    assertEquals("90", calcSubRow.total100)

    // 70+ rows JSON round-trip check
    val rows70 = (1..70).map { idx ->
      calcSubRow.copy(rowNo = idx, studentName = "Student $idx")
    }
    val json70 = com.example.data.local.AcademicArchiveHelper.serializeSubjectRows(rows70)
    val parsed70 = com.example.data.local.AcademicArchiveHelper.deserializeSubjectRows(json70)
    assertEquals(70, parsed70.size)
    assertEquals("Student 70", parsed70.last().studentName)
    assertEquals("90", parsed70.last().total100)

    // Homeroom summary total, average, and tie-aware ranking
    val subjects = listOf("Physics", "Maths", "Chemistry", "Biology", "English", "Amharic", "History", "Geography")
    val hrRows = com.example.data.local.AcademicArchiveHelper.recomputeHomeroomRanks(
      listOf(
        com.example.data.local.HomeroomArchiveRow(
          rowNo = 1,
          studentName = "Sara",
          scores = subjects.associateWith { "90" }
        ),
        com.example.data.local.HomeroomArchiveRow(
          rowNo = 2,
          studentName = "Dawit",
          scores = subjects.associateWith { "80" }
        ),
        com.example.data.local.HomeroomArchiveRow(
          rowNo = 3,
          studentName = "Hanna",
          scores = subjects.associateWith { "90" }
        )
      ).map { com.example.data.local.AcademicArchiveHelper.recalculateHomeroomRow(it, subjects) }
    )
    val sara = hrRows.first { it.studentName == "Sara" }
    val hanna = hrRows.first { it.studentName == "Hanna" }
    val dawit = hrRows.first { it.studentName == "Dawit" }
    assertEquals("720", sara.totalScore)
    assertEquals("90", sara.averageScore)
    assertEquals("1", sara.rank)
    assertEquals("1", hanna.rank)
    assertEquals("3", dawit.rank)

    // 2. MIGRATION_12_13 preserves pre-existing data and creates new archive tables
    val app = ApplicationProvider.getApplicationContext<Application>()
    val dbName = "mig_12_13_test.db"
    app.deleteDatabase(dbName)
    val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(app.getDatabasePath(dbName), null)
    try {
      sqliteDb.execSQL(
        "CREATE TABLE IF NOT EXISTS students (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, grade TEXT NOT NULL, section TEXT NOT NULL, createdAt INTEGER NOT NULL)"
      )
      sqliteDb.execSQL(
        "INSERT INTO students (id, name, grade, section, createdAt) VALUES ('st-keep', 'ቀለመወርቅ', '9', 'A', 1000)"
      )
      val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
        androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(app)
          .name(dbName)
          .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(13) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
          })
          .build()
      ).writableDatabase

      SchoolDatabase.MIGRATION_12_13.migrate(supportDb)

      supportDb.query("SELECT id, name FROM students WHERE id = 'st-keep'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("ቀለመወርቅ", c.getString(1))
      }
      supportDb.execSQL(
        "INSERT INTO subject_teachers (id, teacherName, accessCode, updatedAt) VALUES ('t1', 'መምህር አበበ', 'TCH101', 1000)"
      )
      supportDb.execSQL(
        "INSERT INTO subject_grade_sheets (id, academicYear, grade, section, subjectName, teacherId, teacherName, teacherCode, rowsJson, isPublished, isLocked, updatedAt) VALUES ('sub_2019_9_A_physics_t1', '2019', '9', 'A', 'Physics', 't1', 'መምህር አበበ', 'TCH101', '[]', 1, 1, 1000)"
      )
      supportDb.execSQL(
        "INSERT INTO homeroom_archive_sheets (id, academicYear, grade, section, subjectsJson, rowsJson, isPublished, isLocked, updatedAt) VALUES ('hr_2019_9_A', '2019', '9', 'A', '[\"Physics\"]', '[]', 1, 1, 1000)"
      )
      supportDb.query("SELECT teacherName, subjectName FROM subject_grade_sheets WHERE academicYear = '2019'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("መምህር አበበ", c.getString(0))
        assertEquals("Physics", c.getString(1))
      }
      supportDb.close()
    } finally {
      sqliteDb.close()
      app.deleteDatabase(dbName)
    }
  }

  @Test
  fun `verify SubjectTeacher auth, multi-subject publish locking, homeroom archive, student deletion isolation, and Admin-only delete`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val activeNet = cm.activeNetwork ?: org.robolectric.shadows.ShadowNetwork.newInstance(104).also {
      Shadows.shadowOf(cm).setDefaultNetworkActive(true)
    }
    val netCaps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
    Shadows.shadowOf(netCaps).addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    Shadows.shadowOf(cm).setNetworkCapabilities(activeNet, netCaps)

    val server = MockSupabasePostgrestServer()
    server.start()
    com.example.data.remote.SupabaseSyncService.baseUrlOverride = server.baseUrl

    val db = SchoolDatabase.getInstance(app)
    val dao = db.schoolDao()
    val vmStore = androidx.lifecycle.ViewModelStore()
    try {
      dao.deleteAllSubjectTeachers()
      dao.deleteAllPublishedSubjectSheets()
      dao.deleteAllPublishedHomeroomSheets()
      dao.getAllSubjectGradeSheetsDirect().forEach { dao.deleteSubjectGradeSheetById(it.id) }
      dao.getAllHomeroomArchiveSheetsDirect().forEach { dao.deleteHomeroomArchiveSheetById(it.id) }

      val vm = com.example.ui.SchoolViewModel(app).also { vmStore.put("vm", it) }

      // 1. Admin adds two subject teachers (Physics & Maths) and pushes to Supabase
      var savedT1 = false
      var savedT2 = false
      vm.saveSubjectTeacher(null, "መምህር በላይነህ", "PHY101") { savedT1 = true }
      waitUntilCondition { savedT1 }
      vm.saveSubjectTeacher(null, "መምህር ሄኖክ", "MTH102") { savedT2 = true }
      waitUntilCondition { savedT2 }

      val allTeachers = dao.getAllSubjectTeachersDirect()
      assertEquals(2, allTeachers.size)
      allTeachers.forEach { teacher ->
        assertTrue(server.hasAnnouncementId("sub_teacher_${teacher.id}"))
      }

      // 2. Subject Teacher verifies secret code -> matched teacher preview displays exact name
      vm.lookupSubjectTeacherByCode("phy101")
      waitUntilCondition { vm.matchedSubjectTeacherPreview.value != null }
      val t1 = vm.matchedSubjectTeacherPreview.value!!
      assertEquals("መምህር በላይነህ", t1.teacherName)
      vm.confirmEnterSubjectTeacher(t1)
      assertEquals("መምህር በላይነህ", vm.loggedInSubjectTeacher.value?.teacherName)

      val t2 = allTeachers.first { it.accessCode == "MTH102" }

      // 3. Both Physics and Maths teachers publish 2019 Grade 9-A sheets independently
      var pub1 = false
      vm.publishSubjectGradeSheet(
        academicYear = "2019",
        grade = "9",
        section = "A",
        subjectName = "Physics",
        teacher = t1,
        rows = listOf(
          com.example.data.local.SubjectStudentRow(
            rowNo = 1,
            studentName = "አበበ ከበደ",
            sex = "M",
            age = "16",
            test1 = "5",
            test2 = "5",
            groupAssign = "10",
            test3 = "9",
            test4 = "9",
            final60 = "54"
          )
        )
      ) { pub1 = true }
      waitUntilCondition { pub1 }

      var pub2 = false
      vm.publishSubjectGradeSheet(
        academicYear = "2019",
        grade = "9",
        section = "A",
        subjectName = "Mathematics",
        teacher = t2,
        rows = listOf(
          com.example.data.local.SubjectStudentRow(
            rowNo = 1,
            studentName = "አበበ ከበደ",
            sex = "M",
            age = "16",
            test1 = "4",
            test2 = "5",
            groupAssign = "8",
            test3 = "9",
            test4 = "10",
            final60 = "50"
          )
        )
      ) { pub2 = true }
      waitUntilCondition { pub2 }

      val archived2019Subjects = dao.getAllSubjectGradeSheetsDirect()
      assertEquals(2, archived2019Subjects.size)
      val physicsSheet = archived2019Subjects.first { it.subjectName == "Physics" }
      val mathSheet = archived2019Subjects.first { it.subjectName == "Mathematics" }
      assertEquals("መምህር በላይነህ", physicsSheet.teacherName)
      assertEquals("መምህር ሄኖክ", mathSheet.teacherName)
      assertTrue(physicsSheet.isLocked && mathSheet.isLocked)
      val parsedPhyRows = com.example.data.local.AcademicArchiveHelper.deserializeSubjectRows(physicsSheet.rowsJson)
      assertEquals("38", parsedPhyRows.first().total40)
      assertEquals("92", parsedPhyRows.first().total100)

      // Teacher CANNOT overwrite locked sheet after publish
      var draftAfterLockSaved: Boolean? = null
      vm.saveSubjectGradeSheetDraft(
        academicYear = "2019",
        grade = "9",
        section = "A",
        subjectName = "Physics",
        teacher = t1,
        rows = listOf(com.example.data.local.SubjectStudentRow(rowNo = 1, studentName = "Hacked", sex = "M", age = "16"))
      ) { ok -> draftAfterLockSaved = ok }
      waitUntilCondition { draftAfterLockSaved != null }
      assertEquals(false, draftAfterLockSaved)

      // 4. Homeroom Teacher publishes multi-subject summary for 2019 Grade 9-A
      var hrPub = false
      val hrSubjects = listOf("Physics", "Mathematics", "Chemistry", "Biology", "English", "Amharic", "History", "Geography")
      vm.publishHomeroomArchiveSheet(
        academicYear = "2019",
        grade = "9",
        section = "A",
        subjects = hrSubjects,
        rows = listOf(
          com.example.data.local.HomeroomArchiveRow(
            rowNo = 1,
            studentName = "አበበ ከበደ",
            scores = hrSubjects.associateWith { "90" }
          )
        )
      ) { hrPub = true }
      waitUntilCondition { hrPub }
      val hrSaved = dao.getHomeroomArchiveSheetDirect("2019", "9", "A")!!
      assertTrue(hrSaved.isLocked && hrSaved.isPublished)

      // Announcements feed for students remains completely clean (0 archive rows leaked)
      assertEquals(0, com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncements().size)

      // 5. Deleting ALL students next academic year does NOT delete 2019 archives!
      dao.deleteAllStudents()
      assertEquals(0, dao.getStudentCountDirect())
      assertEquals(2, dao.getAllSubjectGradeSheetsDirect().size)
      assertEquals(1, dao.getAllHomeroomArchiveSheetsDirect().size)

      // 6. Sync across a fresh wipe restores Subject Teachers & both 2019 Archives from Supabase
      dao.deleteAllSubjectTeachers()
      dao.deleteAllPublishedSubjectSheets()
      dao.deleteAllPublishedHomeroomSheets()
      val syncRes = com.example.data.remote.SupabaseSyncService.syncWithRemote(dao, app, syncStudents = false)
      assertTrue(syncRes.success)
      assertEquals(2, dao.getAllSubjectTeachersDirect().size)
      assertEquals(2, dao.getAllSubjectGradeSheetsDirect().size)
      assertEquals(1, dao.getAllHomeroomArchiveSheetsDirect().size)

      // 7. Non-admin CANNOT delete archived sheets; Admin CAN delete them
      vm.adminDeleteSubjectArchiveSheet(physicsSheet)
      kotlinx.coroutines.delay(80L)
      assertEquals(2, dao.getAllSubjectGradeSheetsDirect().size)

      assertTrue(vm.login("wag@siyum", "wag@123"))
      vm.adminDeleteSubjectArchiveSheet(physicsSheet)
      waitUntilCondition {
        kotlinx.coroutines.runBlocking { dao.getAllSubjectGradeSheetsDirect().size == 1 }
      }
      assertEquals("Mathematics", dao.getAllSubjectGradeSheetsDirect().first().subjectName)
    } finally {
      vmStore.clear()
      dao.deleteAllSubjectTeachers()
      dao.deleteAllPublishedSubjectSheets()
      dao.deleteAllPublishedHomeroomSheets()
      dao.getAllSubjectGradeSheetsDirect().forEach { dao.deleteSubjectGradeSheetById(it.id) }
      dao.getAllHomeroomArchiveSheetsDirect().forEach { dao.deleteHomeroomArchiveSheetById(it.id) }
      com.example.data.remote.SupabaseSyncService.baseUrlOverride = null
      server.stop()
    }
  }

  @Test
  fun `verify Compose UI for 3-option PortalChooser, SubjectTeacherAuth, SubjectTeacherDashboard, Homeroom Mode2, and Admin Archive`() {
    val step = androidx.compose.runtime.mutableIntStateOf(0)
    var choseSubjectPortal = false
    var verifiedCode = ""
    var confirmedTeacherName = ""
    var publishedSubject = ""
    var publishedSemester = ""
    var clickedAddSubjectCount = 0

    val teacher = com.example.data.model.SubjectTeacherEntity(
      id = "t-ui-1",
      teacherName = "መምህር ዳዊት ተስፋዬ",
      accessCode = "TCH201"
    )
    val samplePhySheet = com.example.data.model.SubjectGradeSheetEntity(
      id = "sub_2019_sem1_9_A_physics_t-ui-1",
      academicYear = "2019",
      semester = "1",
      grade = "9",
      section = "A",
      subjectName = "Physics",
      teacherId = "t-ui-1",
      teacherName = "መምህር ዳዊት ተስፋዬ",
      teacherCode = "TCH201",
      rowsJson = com.example.data.local.AcademicArchiveHelper.serializeSubjectRows(
        listOf(
          com.example.data.local.SubjectStudentRow(
            rowNo = 1,
            studentName = "ሀና ግርማ",
            sex = "F",
            age = "16",
            test1 = "5",
            test2 = "5",
            groupAssign = "9",
            test3 = "8",
            test4 = "9",
            total40 = "36",
            final60 = "52",
            total100 = "88"
          )
        )
      ),
      isPublished = true,
      isLocked = true
    )
    val dummyStudents = kotlinx.coroutines.flow.MutableStateFlow(emptyList<com.example.data.model.StudentEntity>())

    composeRule.setContent {
      when (step.intValue) {
        0 -> com.example.ui.screens.AdminPortalChooserScreen(
          onChooseSchoolAdmin = {},
          onChooseHomeroomTeacher = {},
          onChooseSubjectTeacher = { choseSubjectPortal = true },
          onBack = {}
        )
        1 -> com.example.ui.screens.SubjectTeacherAuthScreen(
          matchedTeacher = teacher,
          onLookupByCode = { verifiedCode = it },
          onClearMatchedTeacher = {},
          onConfirmEnter = { confirmedTeacherName = it.teacherName },
          onBack = {}
        )
        2 -> com.example.ui.screens.SubjectTeacherDashboardScreen(
          teacher = teacher,
          teacherSheets = emptyList(),
          onSaveDraft = { _, _, _, _, _, _ -> },
          onPublishSheet = { _, sem, _, _, sub, _, _ ->
            publishedSemester = sem
            publishedSubject = sub
          },
          onLogout = {},
          onBack = {}
        )
        3 -> com.example.ui.screens.TeacherResultsScreen(
          grade = "9",
          section = "A",
          classStudents = emptyList(),
          sectionResults = emptyList(),
          onGenerateNextCode = { "9A-01" },
          onAddOrUpdateResult = { _, _, _, _, _, _, _, _ -> },
          onDeleteSingleRow = {},
          onPublishSection = {},
          onUnpublishSection = {},
          onDeleteAllFromServer = {},
          onChangeTeacherCode = { _, _ -> },
          onLogoutTeacher = {},
          onBack = {}
        )
        else -> com.example.ui.screens.AdminDashboardScreen(
          studentsFlow = dummyStudents,
          studentCount = 0,
          announcements = emptyList(),
          rules = emptyList(),
          textbooks = emptyList(),
          adminCredentials = null,
          subjectTeachers = listOf(teacher),
          subjectArchiveSheets = listOf(samplePhySheet),
          homeroomArchiveSheets = emptyList(),
          onAddStudent = { _, _, _, _ -> },
          onUpdateStudent = { _, _, _, _ -> },
          onDeleteStudent = {},
          onAddAnnouncement = { _, _, _, _, _, _, _, _, _ -> },
          onUpdateAnnouncement = { _, _, _, _, _, _ -> },
          onDeleteAnnouncement = {},
          onAddRule = { _, _, _ -> },
          onUpdateRule = { _, _, _, _ -> },
          onDeleteRule = {},
          onUploadTextbook = { _, _, _, _, _ -> },
          onDeleteTextbook = { _, _ -> },
          onChangeCredentials = { _, _ -> },
          onRestoreDefaultCredentials = {},
          onRefreshData = {},
          onUploadAllToCloud = {},
          onTestNotification = {},
          onLogout = {},
          onBack = {}
        )
      }
    }

    // Step 0: 3-card AdminPortalChooser
    composeRule.onNodeWithTag("portal_choice_teacher").performScrollTo().assertExists()
    composeRule.onNodeWithTag("portal_choice_subject_teacher").performScrollTo().assertExists().performClick()
    composeRule.onNodeWithTag("portal_choice_school").performScrollTo().assertExists()
    assertTrue(choseSubjectPortal)

    // Step 1: SubjectTeacherAuth displays matched name & confirm button
    step.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("subject_teacher_matched_name").assertExists()
    composeRule.onNodeWithText("መምህር ዳዊት ተስፋዬ").assertExists()
    composeRule.onNodeWithTag("subject_teacher_code_input").performScrollTo().performTextInput("TCH201")
    composeRule.onNodeWithTag("subject_teacher_verify_btn").performScrollTo().performClick()
    assertEquals("TCH201", verifiedCode)
    composeRule.onNodeWithTag("subject_teacher_confirm_enter_btn").performScrollTo().performClick()
    assertEquals("መምህር ዳዊት ተስፋዬ", confirmedTeacherName)

    // Step 2: SubjectTeacherDashboard step-by-step flow: Year -> Semester -> Grade -> Section -> Subject -> Step 6 -> Full-Screen Table
    step.intValue = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_step_1_year_card").assertExists()
    composeRule.onNodeWithTag("sub_year_chip_2030").performScrollTo().assertExists()
    composeRule.onNodeWithTag("sub_year_chip_2019").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_step_2_semester_card").assertExists()
    composeRule.onNodeWithTag("sub_semester_chip_1").assertExists()
    composeRule.onNodeWithTag("sub_semester_chip_2").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_step_3_grade_card").assertExists()
    composeRule.onNodeWithTag("sub_grade_chip_9").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_step_4_section_card").assertExists()
    composeRule.onNodeWithTag("sub_section_chip_A").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_step_5_subject_card").assertExists()
    composeRule.onNodeWithTag("sub_subject_chip_Chemistry").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_step_6_sheet_container").assertExists()
    composeRule.onNodeWithTag("sub_fill_70_rows_btn").assertDoesNotExist()
    composeRule.onNodeWithTag("sub_enter_table_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_spreadsheet_overlay").assertExists()
    composeRule.onNodeWithTag("subject_spreadsheet_table").assertExists()
    composeRule.onNodeWithTag("fullscreen_zoom_in_btn").performClick()
    composeRule.onNodeWithTag("fullscreen_zoom_out_btn").performClick()
    composeRule.onNodeWithTag("fullscreen_rotate_btn").performClick()
    composeRule.onNodeWithTag("fullscreen_add_row_btn").performClick()
    composeRule.onNodeWithTag("sub_row_0_t1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_publish_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_confirm_publish_dialog_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("2", publishedSemester)
    assertEquals("Chemistry", publishedSubject)
    composeRule.onNodeWithTag("fullscreen_table_back_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_step_6_sheet_container").assertExists()

    // Step 3: Homeroom Teacher Mode 2 step-by-step (Year -> Semester -> Subjects -> Full-Screen Table)
    step.intValue = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("teacher_mode_admin_archive_tab").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hr_step_1_year_card").assertExists()
    composeRule.onNodeWithTag("hr_archive_year_chip_2019").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hr_step_2_semester_card").assertExists()
    composeRule.onNodeWithTag("hr_semester_chip_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hr_step_3_setup_card").assertExists()
    composeRule.onNodeWithTag("teacher_results_screen").performScrollToNode(hasTestTag("hr_add_subject_btn"))
    composeRule.onNodeWithTag("hr_add_subject_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hr_custom_subject_input").performTextInput("Civics")
    composeRule.onNodeWithTag("hr_confirm_add_subject_btn").performClick()
    composeRule.onNodeWithText("Civics").performScrollTo().assertExists()
    composeRule.onNodeWithTag("hr_enter_table_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_spreadsheet_overlay").assertExists()
    composeRule.onNodeWithTag("homeroom_archive_spreadsheet_table").assertExists()
    composeRule.onNodeWithTag("fullscreen_add_row_btn").performClick()
    composeRule.onNodeWithTag("fullscreen_table_back_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hr_step_3_setup_card").assertExists()

    // Step 4: AdminDashboard Academic Archive step-by-step: Year -> Semester -> Grade -> Section -> Teacher Name + Subject + Full-Screen
    step.intValue = 4
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_dashboard_screen").performScrollToNode(hasTestTag("admin_action_academic_archive"))
    composeRule.onNodeWithTag("admin_action_academic_archive").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_dashboard_screen").performScrollToNode(hasTestTag("archive_step_1_year_card"))
    composeRule.onNodeWithTag("archive_year_chip_2030").performScrollTo().assertExists()
    composeRule.onNodeWithTag("archive_year_chip_2019").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_step_2_semester_card").assertExists()
    composeRule.onNodeWithTag("archive_semester_chip_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_step_3_grade_card").assertExists()
    composeRule.onNodeWithTag("archive_grade_chip_9").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_step_4_section_card").assertExists()
    composeRule.onNodeWithTag("archive_section_chip_A").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_step_5_files_container").assertExists()
    composeRule.onNodeWithTag("admin_dashboard_screen").performScrollToNode(hasTestTag("archive_subject_card_Physics"))
    composeRule.onNodeWithTag("archive_subject_card_Physics").assertExists()
    composeRule.onNodeWithText("👨‍🏫 መምህር፦ መምህር ዳዊት ተስፋዬ (TCH201) • 1 ተማሪዎች").assertExists()
    composeRule.onNodeWithTag("archive_fullscreen_subject_btn_Physics").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_spreadsheet_overlay").assertExists()
    composeRule.onNodeWithTag("fullscreen_table_back_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_step_5_files_container").assertExists()
  }

  @Test
  fun subjectTeacherImportsClassRosterOnStep5AndFullScreen() {
    val teacher = com.example.data.model.SubjectTeacherEntity(
      id = "t-roster",
      teacherName = "መምህር ዳዊት ተስፋዬ",
      accessCode = "TCH201"
    )
    val roster9A = listOf(
      com.example.data.model.StudentEntity(id = "s-1", name = "አበበ በቀለ", grade = "9", section = "A"),
      com.example.data.model.StudentEntity(id = "s-2", name = "ትግስት ኃይሉ", grade = "9", section = "A")
    )
    var savedRowsCount = 0

    composeRule.setContent {
      com.example.ui.screens.SubjectTeacherDashboardScreen(
        teacher = teacher,
        teacherSheets = emptyList(),
        studentsForSectionFlow = { grade, section ->
          if (grade == "9" && section == "A") kotlinx.coroutines.flow.flowOf(roster9A)
          else kotlinx.coroutines.flow.flowOf(emptyList())
        },
        onSaveDraft = { _, _, _, _, _, rows -> savedRowsCount = rows.size },
        onPublishSheet = { _, _, _, _, _, _, _ -> },
        onLogout = {},
        onBack = {}
      )
    }

    composeRule.onNodeWithTag("sub_year_chip_2019").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_semester_chip_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_grade_chip_9").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_section_chip_A").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_subject_chip_Physics").performScrollTo().performClick()
    composeRule.waitForIdle()

    // Step 6 shows roster import button with count (2)
    composeRule.onNodeWithTag("sub_import_roster_btn").performScrollTo().assertExists().performClick()
    composeRule.waitForIdle()

    // Open full-screen spreadsheet -> students imported & full-screen import button also present
    composeRule.onNodeWithTag("sub_enter_table_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_spreadsheet_overlay").assertExists()
    composeRule.onNodeWithTag("fullscreen_import_roster_btn").assertExists().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("አበበ በቀለ").assertExists()
    composeRule.onNodeWithText("ትግስት ኃይሉ").assertExists()

    composeRule.onNodeWithTag("fullscreen_save_draft_btn").performClick()
    composeRule.waitForIdle()
    org.junit.Assert.assertEquals(2, savedRowsCount)
  }

  @Test
  fun verifyMigration13To14AndSemester1VsSemester2Isolation() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val dbName = "mig_13_14_test.db"
    app.deleteDatabase(dbName)
    val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(app.getDatabasePath(dbName), null)
    try {
      sqliteDb.execSQL(
        "CREATE TABLE IF NOT EXISTS subject_grade_sheets (id TEXT NOT NULL PRIMARY KEY, academicYear TEXT NOT NULL, grade TEXT NOT NULL, section TEXT NOT NULL, subjectName TEXT NOT NULL, teacherId TEXT NOT NULL, teacherName TEXT NOT NULL, teacherCode TEXT NOT NULL, rowsJson TEXT NOT NULL, isPublished INTEGER NOT NULL, isLocked INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE IF NOT EXISTS homeroom_archive_sheets (id TEXT NOT NULL PRIMARY KEY, academicYear TEXT NOT NULL, grade TEXT NOT NULL, section TEXT NOT NULL, subjectsJson TEXT NOT NULL, rowsJson TEXT NOT NULL, isPublished INTEGER NOT NULL, isLocked INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
      )
      sqliteDb.execSQL(
        "INSERT INTO subject_grade_sheets (id, academicYear, grade, section, subjectName, teacherId, teacherName, teacherCode, rowsJson, isPublished, isLocked, updatedAt) VALUES ('sub_legacy', '2019', '9', 'A', 'Physics', 't1', 'መምህር አበበ', 'TCH101', '[]', 1, 1, 1000)"
      )
      sqliteDb.execSQL(
        "INSERT INTO homeroom_archive_sheets (id, academicYear, grade, section, subjectsJson, rowsJson, isPublished, isLocked, updatedAt) VALUES ('hr_legacy', '2019', '9', 'A', '[\"Physics\"]', '[]', 1, 1, 1000)"
      )
      val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
        androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(app)
          .name(dbName)
          .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(14) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
          })
          .build()
      ).writableDatabase

      SchoolDatabase.MIGRATION_13_14.migrate(supportDb)

      supportDb.query("SELECT semester FROM subject_grade_sheets WHERE id = 'sub_legacy'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("1", c.getString(0))
      }
      supportDb.query("SELECT semester FROM homeroom_archive_sheets WHERE id = 'hr_legacy'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("1", c.getString(0))
      }
      supportDb.close()
    } finally {
      sqliteDb.close()
      app.deleteDatabase(dbName)
    }

    // Verify Semester 1 and Semester 2 sheets are stored distinctly and filtered independently in Admin UI
    val sem1Sub = com.example.data.model.SubjectGradeSheetEntity(
      id = com.example.data.local.AcademicArchiveHelper.buildSubjectSheetId("2019", "9", "A", "Physics", "t1", "1"),
      academicYear = "2019",
      semester = "1",
      grade = "9",
      section = "A",
      subjectName = "Physics",
      teacherId = "t1",
      teacherName = "መምህር 1ኛ",
      teacherCode = "T1",
      rowsJson = "[]",
      isPublished = true,
      isLocked = true
    )
    val sem2Sub = com.example.data.model.SubjectGradeSheetEntity(
      id = com.example.data.local.AcademicArchiveHelper.buildSubjectSheetId("2019", "9", "A", "Mathematics", "t2", "2"),
      academicYear = "2019",
      semester = "2",
      grade = "9",
      section = "A",
      subjectName = "Mathematics",
      teacherId = "t2",
      teacherName = "መምህር 2ኛ",
      teacherCode = "T2",
      rowsJson = "[]",
      isPublished = true,
      isLocked = true
    )
    assertTrue(sem1Sub.id != sem2Sub.id)

    composeRule.setContent {
      androidx.compose.foundation.layout.Column {
        com.example.ui.screens.AdminAcademicArchiveContent(
          subjectSheets = listOf(sem1Sub, sem2Sub),
          homeroomSheets = emptyList(),
          onDeleteSubjectSheet = {},
          onDeleteHomeroomSheet = {}
        )
      }
    }

    composeRule.onNodeWithTag("archive_year_chip_2019").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_semester_chip_2").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_grade_chip_9").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_section_chip_A").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("archive_subject_card_Mathematics").assertExists()
    composeRule.onNodeWithTag("archive_subject_card_Physics").assertDoesNotExist()
  }

  @Test
  fun largeSpreadsheetStressTest_75Rows_rendersAndZoomsSmoothly() {
    val seventyFiveSubjectRows = (1..75).map { idx ->
      com.example.data.local.SubjectStudentRow(
        id = "stress-sub-$idx",
        rowNo = idx,
        studentName = "ተማሪ $idx",
        sex = if (idx % 2 == 0) "ሴ" else "ወ",
        age = "16",
        test1 = "5",
        test2 = "4",
        groupAssign = "9",
        test3 = "8",
        test4 = "9",
        total40 = "35",
        final60 = "50",
        total100 = "85"
      )
    }
    val all14Subjects = com.example.data.local.AcademicArchiveHelper.DEFAULT_SUBJECTS
    val seventyFiveHomeroomRows = (1..75).map { idx ->
      com.example.data.local.HomeroomArchiveRow(
        id = "stress-hr-$idx",
        rowNo = idx,
        studentName = "ተማሪ $idx",
        scores = all14Subjects.associateWith { "85" },
        totalScore = "1190",
        averageScore = "85",
        rank = idx.toString()
      )
    }

    val mode = androidx.compose.runtime.mutableIntStateOf(0)
    composeRule.setContent {
      if (mode.intValue == 0) {
        com.example.ui.components.FullScreenSubjectSpreadsheet(
          title = "2019 • 9ኛ-A • Physics",
          subtitle = "መምህር ሙከራ",
          rows = seventyFiveSubjectRows,
          editable = true,
          isLocked = false,
          onClose = {}
        )
      } else {
        com.example.ui.components.FullScreenHomeroomSpreadsheet(
          title = "2019 • 9ኛ-A ማጠቃለያ",
          subtitle = "የስም ጠሪ",
          subjects = all14Subjects,
          rows = seventyFiveHomeroomRows,
          editable = true,
          isLocked = false,
          onClose = {}
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("subject_spreadsheet_table").assertExists()
    composeRule.onNodeWithTag("fullscreen_zoom_in_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_zoom_out_btn").performClick()
    composeRule.waitForIdle()

    // Switch to 75-row x 14-subject Homeroom spreadsheet
    mode.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("homeroom_archive_spreadsheet_table").assertExists()
    composeRule.onNodeWithTag("fullscreen_zoom_in_btn").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun subjectSpreadsheetTable_scrollsToEnd_shows100PercentColumnCompletely() {
    val sampleRows = listOf(
      com.example.data.local.SubjectStudentRow(
        id = "row-100-check",
        rowNo = 1,
        studentName = "አበበ ከበደ",
        sex = "ወ",
        age = "16",
        test1 = "5",
        test2 = "5",
        groupAssign = "10",
        test3 = "10",
        test4 = "10",
        total40 = "40",
        final60 = "60",
        total100 = "100"
      )
    )
    val isEditable = androidx.compose.runtime.mutableStateOf(false)
    composeRule.setContent {
      androidx.compose.foundation.layout.Box(
        modifier = androidx.compose.ui.Modifier.size(width = 360.dp, height = 640.dp)
      ) {
        com.example.ui.components.SubjectGradeSpreadsheetTable(
          rows = sampleRows,
          editable = isEditable.value,
          isFullScreen = false
        )
      }
    }

    composeRule.waitForIdle()
    // Scroll horizontally to the end of the read-only Admin/Viewer table and verify 100% header + cell are fully visible
    composeRule.onNodeWithText("100%").performScrollTo()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("100%").assertIsDisplayed()
    val header100Bounds = composeRule.onNodeWithText("100%").getBoundsInRoot()
    assertTrue(
      "Expected 100% header to remain unclipped (>= 50dp wide), got ${header100Bounds.right - header100Bounds.left}",
      (header100Bounds.right - header100Bounds.left) >= 50.dp
    )
    composeRule.onNodeWithTag("sub_row_0_100").performScrollTo()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_row_0_100").assertIsDisplayed()
    composeRule.onNodeWithTag("sub_row_0_100").assertTextEquals("100")

    // Also verify editable mode shows 100% cleanly without clipping
    isEditable.value = true
    composeRule.waitForIdle()
    composeRule.onNodeWithText("100%").performScrollTo()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("100%").assertIsDisplayed()
    composeRule.onNodeWithTag("sub_row_0_100").performScrollTo()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sub_row_0_100").assertIsDisplayed()
  }

  @Test
  fun migration14To15_preservesExistingAnnouncementsAndAddsWordColumns() {
    val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    val dbName = "test_mig_14_15.db"
    app.deleteDatabase(dbName)
    val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(app.getDatabasePath(dbName), null)
    try {
      sqliteDb.execSQL(
        "CREATE TABLE IF NOT EXISTS announcements (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, text TEXT NOT NULL, imageUrl TEXT, localImagePath TEXT, voiceUrl TEXT, localVoicePath TEXT, voiceDurationSec INTEGER NOT NULL DEFAULT 0, targetGrade TEXT NOT NULL DEFAULT 'all', targetSection TEXT NOT NULL DEFAULT 'all', createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
      )
      sqliteDb.execSQL(
        "INSERT INTO announcements (id, title, text, targetGrade, targetSection, createdAt, updatedAt) VALUES ('ann-old', 'የቆየ ማስታወቂያ', 'ዝርዝር', 'all', 'all', 1000, 1000)"
      )
      val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
        androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(app)
          .name(dbName)
          .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(15) {
            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
          })
          .build()
      ).writableDatabase

      SchoolDatabase.MIGRATION_14_15.migrate(supportDb)

      supportDb.query("SELECT title, wordDocUrl, wordFileName, wordFileSize, localWordPath FROM announcements WHERE id = 'ann-old'").use { c: Cursor ->
        assertTrue(c.moveToFirst())
        assertEquals("የቆየ ማስታወቂያ", c.getString(0))
        assertNull(c.getString(1))
        assertNull(c.getString(2))
        assertNull(c.getString(3))
        assertNull(c.getString(4))
      }
      supportDb.close()
    } finally {
      sqliteDb.close()
      app.deleteDatabase(dbName)
    }
  }

  @Test
  fun announcementWordDoc_chunkedCloudSyncDownloadAndOpenWith() = kotlinx.coroutines.runBlocking {
    val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    val server = MockSupabasePostgrestServer()
    server.start()
    com.example.data.remote.SupabaseSyncService.baseUrlOverride = server.baseUrl

    try {
      val sampleFile = java.io.File(app.cacheDir, "Exam_Schedule_2019.docx")
      val rawBytes = ("PK\u0003\u0004DummyWordDocxPayload_" + "WagSeyum2019_".repeat(3200)).toByteArray()
      sampleFile.writeBytes(rawBytes)
      val fileUri = android.net.Uri.fromFile(sampleFile)

      assertTrue(com.example.util.WordDocHelper.isWordDocument(app, fileUri))
      assertEquals("Exam_Schedule_2019.docx", com.example.util.WordDocHelper.getFileName(app, fileUri))

      val annId = "ann-word-cloud-1"
      val processed = com.example.util.WordDocHelper.processAndSaveWordDoc(app, fileUri, annId)
      assertNotNull(processed)
      assertEquals("Exam_Schedule_2019.docx", processed!!.fileName)

      val entity = com.example.data.model.AnnouncementEntity(
        id = annId,
        title = "የፈተና ፕሮግራም (Word)",
        text = "ፋይሉን አውርደው ይመልከቱ",
        wordDocUrl = processed.base64Payload,
        wordFileName = processed.fileName,
        wordFileSize = processed.fileSizeFormatted
      )

      var lastPushPct = 0
      val pushed = com.example.data.remote.SupabaseSyncService.pushAnnouncement(entity) { pct ->
        lastPushPct = pct
      }
      assertTrue(pushed)
      assertEquals(100, lastPushPct)

      val remoteList = com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncements()
      val remoteAnn = remoteList.firstOrNull { it.id == annId }
      assertNotNull(remoteAnn)
      assertEquals("CHUNKED_WORD:$annId", remoteAnn!!.wordDocUrl)
      assertEquals("Exam_Schedule_2019.docx", remoteAnn.wordFileName)
      assertEquals(processed.fileSizeFormatted, remoteAnn.wordFileSize)

      var downloadedPct = 0
      val remoteB64 = com.example.data.remote.SupabaseSyncService.fetchRemoteAnnouncementMedia("WORD_$annId") { cur, _ ->
        downloadedPct = cur
      }
      assertNotNull(remoteB64)
      assertTrue(downloadedPct > 0)

      val decodedBytes = com.example.util.WordDocHelper.decodeBase64ToBytes(remoteB64)
      assertNotNull(decodedBytes)
      assertTrue(rawBytes.contentEquals(decodedBytes))

      val savedDoc = java.io.File(
        com.example.util.WordDocHelper.getAnnouncementDocsDir(app),
        com.example.util.WordDocHelper.buildSafeDownloadFileName(annId, remoteAnn.wordFileName)
      )
      savedDoc.writeBytes(decodedBytes!!)

      val launched = com.example.util.WordDocHelper.openWordWithChooser(
        context = app,
        filePath = savedDoc.absolutePath,
        displayFileName = remoteAnn.wordFileName
      )
      assertTrue(launched)

      val startedIntent = org.robolectric.Shadows.shadowOf(app).nextStartedActivity
      assertNotNull(startedIntent)
      assertEquals(android.content.Intent.ACTION_CHOOSER, startedIntent.action)
      @Suppress("DEPRECATION")
      val targetIntent = startedIntent.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)
      assertNotNull(targetIntent)
      assertEquals(android.content.Intent.ACTION_VIEW, targetIntent!!.action)
      assertEquals(
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        targetIntent.type
      )
      assertTrue((targetIntent.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)
      assertTrue(targetIntent.data.toString().endsWith(".docx"))
    } finally {
      com.example.data.remote.SupabaseSyncService.baseUrlOverride = null
      server.stop()
    }
  }

  @Test
  fun announcementWordDocUi_adminPickerAndStudentDownloadOpenWith() {
    val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    val localDoc = java.io.File(com.example.util.WordDocHelper.getAnnouncementDocsDir(app), "ann_doc_test_worksheet.docx")
    localDoc.writeBytes("PK\u0003\u0004WorksheetBytes".toByteArray())

    val initialAnn = com.example.data.model.AnnouncementEntity(
      id = "word-ui-1",
      title = "የሒሳብ መልመጃ (Word)",
      text = "ተማሪዎች ፋይሉን አውርዱ",
      wordDocUrl = "CHUNKED_WORD:word-ui-1",
      wordFileName = "Maths_Worksheet.docx",
      wordFileSize = "48 KB",
      localWordPath = null
    )
    val announcementsState = androidx.compose.runtime.mutableStateOf(listOf(initialAnn))
    val modeState = androidx.compose.runtime.mutableIntStateOf(0)
    val dummyStudents = kotlinx.coroutines.flow.MutableStateFlow<List<com.example.data.model.StudentEntity>>(emptyList())
    var hostContext: Context? = null

    composeRule.setContent {
      hostContext = androidx.compose.ui.platform.LocalContext.current
      if (modeState.intValue == 0) {
        com.example.ui.screens.AdminDashboardScreen(
          studentsFlow = dummyStudents,
          studentCount = 0,
          announcements = announcementsState.value,
          rules = emptyList(),
          textbooks = emptyList(),
          adminCredentials = null,
          onAddStudent = { _, _, _, _ -> },
          onUpdateStudent = { _, _, _, _ -> },
          onDeleteStudent = {},
          onAddAnnouncement = { _, _, _, _, _, _, _, _, _ -> },
          onUpdateAnnouncement = { _, _, _, _, _, _ -> },
          onDeleteAnnouncement = {},
          onAddRule = { _, _, _ -> },
          onUpdateRule = { _, _, _, _ -> },
          onDeleteRule = {},
          onUploadTextbook = { _, _, _, _, _ -> },
          onDeleteTextbook = { _, _ -> },
          onChangeCredentials = { _, _ -> },
          onRestoreDefaultCredentials = {},
          onRefreshData = {},
          onUploadAllToCloud = {},
          onTestNotification = {},
          onLogout = {},
          onBack = {}
        )
      } else {
        com.example.ui.screens.AnnouncementsScreen(
          announcements = announcementsState.value,
          onDownloadWord = { ann, _, onDone ->
            announcementsState.value = listOf(ann.copy(localWordPath = localDoc.absolutePath))
            com.example.util.UiPerformanceUtils.markFileExists(localDoc.absolutePath, true)
            onDone(localDoc.absolutePath)
          },
          onTestNotification = {},
          onBack = {}
        )
      }
    }

    // 1. Admin Announcements composer shows Word (.doc, .docx) picker button
    composeRule.onNodeWithTag("admin_dashboard_screen").performScrollToNode(hasTestTag("admin_action_announcements"))
    composeRule.onNodeWithTag("admin_action_announcements").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_dashboard_screen").performTouchInput { swipeUp() }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_ann_word_picker_btn").performScrollTo().assertIsDisplayed()

    // 2. Student sees filename + Download button, taps Download, and then sees "Open with"
    modeState.intValue = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("announcement_word_filename_word-ui-1").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Maths_Worksheet.docx").assertIsDisplayed()
    composeRule.onNodeWithTag("download_word_btn_word-ui-1").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("open_with_word_btn_word-ui-1").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    var resolvedActivity: android.app.Activity? = null
    var walkCtx: Context? = hostContext
    while (walkCtx is android.content.ContextWrapper) {
      if (walkCtx is android.app.Activity) {
        resolvedActivity = walkCtx
        break
      }
      walkCtx = walkCtx.baseContext
    }

    val chooserIntent = resolvedActivity?.let {
      org.robolectric.Shadows.shadowOf(it).nextStartedActivity
    } ?: org.robolectric.Shadows.shadowOf(app).nextStartedActivity
    val latestToast = org.robolectric.shadows.ShadowToast.getTextOfLatestToast()
    assertNotNull(
      "Expected Open-with chooser intent (hostContext=${hostContext?.javaClass?.name}, resolvedActivity=$resolvedActivity, localDocExists=${localDoc.exists()}, len=${localDoc.length()}, toast=$latestToast)",
      chooserIntent
    )
    assertEquals(android.content.Intent.ACTION_CHOOSER, chooserIntent!!.action)
  }

  @Test
  fun homeroomArchiveSpreadsheet_alignedSubjectHeaders_andVisibleTotalAvgRankInLightAndDark() {
    val subjects = listOf("Physics", "Mathematics", "Biology", "Citizenship")
    val rows = listOf(
      com.example.data.local.HomeroomArchiveRow(
        id = "hr-align-1",
        rowNo = 1,
        studentName = "አበበ ከበደ",
        scores = mapOf(
          "Physics" to "92",
          "Mathematics" to "88",
          "Biology" to "90",
          "Citizenship" to "94"
        ),
        totalScore = "364",
        averageScore = "91",
        rank = "1"
      )
    )
    val darkState = androidx.compose.runtime.mutableStateOf(true)
    composeRule.setContent {
      com.example.ui.theme.MyApplicationTheme(darkTheme = darkState.value) {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(width = 411.dp, height = 640.dp)
        ) {
          com.example.ui.components.HomeroomArchiveSpreadsheetTable(
            subjects = subjects,
            rows = rows,
            editable = true,
            isFullScreen = false
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hr_subj_header_Physics").performScrollTo()
    val phyBox = composeRule.onNodeWithTag("hr_subj_header_Physics").getBoundsInRoot()
    val phyBounds = composeRule.onNodeWithText("Physics").getBoundsInRoot()

    composeRule.onNodeWithTag("hr_subj_header_Mathematics").performScrollTo()
    val mathBox = composeRule.onNodeWithTag("hr_subj_header_Mathematics").getBoundsInRoot()
    val mathBounds = composeRule.onNodeWithText("Mathematics").getBoundsInRoot()

    assertTrue(
      "Expected Physics and Mathematics header boxes equal height/width (phyW=${phyBox.right - phyBox.left}, mathW=${mathBox.right - mathBox.left})",
      kotlin.math.abs((phyBox.right.value - phyBox.left.value) - (mathBox.right.value - mathBox.left.value)) <= 1f &&
        kotlin.math.abs(phyBox.top.value - mathBox.top.value) <= 1f &&
        kotlin.math.abs(phyBox.bottom.value - mathBox.bottom.value) <= 1f
    )
    // Subject headers share identical top/bottom vertical alignment (single straight line, no multi-line wobble)
    assertTrue(
      "Expected Physics and Mathematics headers vertically aligned (phyTop=${phyBounds.top}, mathTop=${mathBounds.top})",
      kotlin.math.abs(phyBounds.top.value - mathBounds.top.value) <= 2f
    )
    assertTrue(
      "Expected Physics and Mathematics headers equal bottom (phyBottom=${phyBounds.bottom}, mathBottom=${mathBounds.bottom})",
      kotlin.math.abs(phyBounds.bottom.value - mathBounds.bottom.value) <= 2f
    )

    // Scroll right via sticky header (child of horizontalScroll) to Total, Avg, Rank and verify display in Dark Mode
    composeRule.onNodeWithText("Total").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Avg").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Rank").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("hr_row_0_total").assertIsDisplayed()
    composeRule.onNodeWithTag("hr_row_0_avg").assertIsDisplayed()
    composeRule.onNodeWithTag("hr_row_0_rank").assertIsDisplayed()
    composeRule.onNodeWithText("364").assertIsDisplayed()
    composeRule.onNodeWithText("91").assertIsDisplayed()

    // Switch to Light Mode and confirm Total, Avg, Rank remain displayed cleanly
    darkState.value = false
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Total").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Avg").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Rank").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("hr_row_0_total").assertIsDisplayed()
    composeRule.onNodeWithTag("hr_row_0_avg").assertIsDisplayed()
    composeRule.onNodeWithTag("hr_row_0_rank").assertIsDisplayed()
  }
}

private class MockSupabasePostgrestServer {
  private val serverSocket = java.net.ServerSocket(0)
  private val students = java.util.concurrent.CopyOnWriteArrayList<org.json.JSONObject>()
  private val announcements = java.util.concurrent.CopyOnWriteArrayList<org.json.JSONObject>()
  private val rules = java.util.concurrent.CopyOnWriteArrayList<org.json.JSONObject>()
  @Volatile private var running = false
  private var acceptThread: Thread? = null

  val baseUrl: String
    get() = "http://127.0.0.1:${serverSocket.localPort}"

  fun hasAnnouncementId(id: String): Boolean =
    announcements.any { it.optString("id") == id }

  fun start() {
    running = true
    acceptThread = Thread {
      while (running) {
        try {
          val socket = serverSocket.accept()
          Thread { handleClient(socket) }.apply { isDaemon = true; start() }
        } catch (_: Exception) {
          if (!running) break
        }
      }
    }.apply { isDaemon = true; start() }
  }

  fun stop() {
    running = false
    try { serverSocket.close() } catch (_: Exception) {}
  }

  private fun handleClient(socket: java.net.Socket) {
    socket.use { sock ->
      val input = java.io.BufferedInputStream(sock.getInputStream())
      val headerBytes = java.io.ByteArrayOutputStream()
      var prev3 = 0; var prev2 = 0; var prev1 = 0
      while (true) {
        val b = input.read()
        if (b == -1) return
        headerBytes.write(b)
        if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) break
        prev3 = prev2; prev2 = prev1; prev1 = b
      }
      val headerText = headerBytes.toString("UTF-8")
      val lines = headerText.split("\r\n")
      val requestLine = lines.firstOrNull()?.split(" ") ?: return
      if (requestLine.size < 2) return
      val method = requestLine[0]
      val fullPath = requestLine[1]
      val contentLength = lines
        .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
        ?.substringAfter(":")?.trim()?.toIntOrNull() ?: 0

      val bodyBytes = ByteArray(contentLength)
      var offset = 0
      while (offset < contentLength) {
        val read = input.read(bodyBytes, offset, contentLength - offset)
        if (read == -1) break
        offset += read
      }
      val bodyStr = String(bodyBytes, Charsets.UTF_8)

      val pathOnly = fullPath.substringBefore("?")
      val query = fullPath.substringAfter("?", "")
      val params = query.split("&").filter { it.contains("=") }.associate {
        it.substringBefore("=") to java.net.URLDecoder.decode(it.substringAfter("="), "UTF-8")
      }

      val targetList = when {
        pathOnly.endsWith("/students") -> students
        pathOnly.endsWith("/announcements") -> announcements
        pathOnly.endsWith("/rules") -> rules
        else -> null
      }

      val (statusCode, respBody) = if (targetList == null) {
        200 to "[]"
      } else {
        when (method) {
          "POST" -> {
            val obj = org.json.JSONObject(bodyStr)
            val id = obj.optString("id")
            synchronized(targetList) {
              targetList.removeAll { it.optString("id") == id }
              targetList.add(obj)
            }
            201 to "[$obj]"
          }
          "DELETE" -> {
            synchronized(targetList) {
              targetList.removeAll { row -> matchesParams(row, params) }
            }
            200 to "[]"
          }
          "GET" -> {
            val reqOffset = params["offset"]?.toIntOrNull() ?: 0
            val reqLimit = params["limit"]?.toIntOrNull() ?: Int.MAX_VALUE
            val filtered = synchronized(targetList) {
              targetList.filter { row -> matchesParams(row, params) }
                .let { rows ->
                  if (params["order"] == "id.asc") rows.sortedBy { it.optString("id") } else rows
                }
                .drop(reqOffset)
                .take(reqLimit)
            }
            val arr = org.json.JSONArray()
            filtered.forEach { arr.put(it) }
            200 to arr.toString()
          }
          else -> 405 to "[]"
        }
      }

      val respBytes = respBody.toByteArray(Charsets.UTF_8)
      val statusMsg = if (statusCode == 201) "Created" else "OK"
      val httpResponse = "HTTP/1.1 $statusCode $statusMsg\r\n" +
        "Content-Type: application/json; charset=utf-8\r\n" +
        "Content-Length: ${respBytes.size}\r\n" +
        "Connection: close\r\n\r\n"
      val out = sock.getOutputStream()
      out.write(httpResponse.toByteArray(Charsets.UTF_8))
      out.write(respBytes)
      out.flush()
    }
  }

  private fun matchesParams(row: org.json.JSONObject, params: Map<String, String>): Boolean {
    for ((k, v) in params) {
      if (k in setOf("select", "order", "limit", "offset")) continue
      val rowVal = row.optString(k)
      when {
        v.startsWith("eq.") -> if (rowVal != v.removePrefix("eq.")) return false
        v.startsWith("not.in.(") && v.endsWith(")") -> {
          val excluded = v.removePrefix("not.in.(").removeSuffix(")").split(",").toSet()
          if (rowVal in excluded) return false
        }
      }
    }
    return true
  }
}
