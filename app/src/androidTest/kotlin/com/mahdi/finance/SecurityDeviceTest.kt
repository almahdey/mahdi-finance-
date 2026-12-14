package com.mahdi.finance

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mahdi.finance.data.LedgerService
import com.mahdi.finance.data.db.MahdiDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom

/** Security properties of the installed app that can be checked on a device (07). */
@RunWith(AndroidJUnit4::class)
class SecurityDeviceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun noNetworkPermissionAndNoAndroidBackup() {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions?.toList().orEmpty()
        assertFalse("INTERNET must not be requested: $requested", "android.permission.INTERNET" in requested)
        assertFalse("ACCESS_NETWORK_STATE must not be requested", "android.permission.ACCESS_NETWORK_STATE" in requested)
        assertEquals(0, ctx.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun windowIsSecure() {
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            s.onActivity { a ->
                assertTrue(a.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            }
        }
    }

    @Test
    fun databaseIsEncryptedAtRest() = runBlocking<Unit> {
        val name = "security_probe.db"
        ctx.deleteDatabase(name)
        val dek = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val db = MahdiDatabase.open(ctx, dek, name)
        try {
            LedgerService(db).seed("IQD")
        } finally {
            db.close()
        }
        val file = ctx.getDatabasePath(name)
        val bytes = file.readBytes()
        assertTrue(bytes.size > 4096)
        assertFalse("SQLite header must not be readable", String(bytes, 0, 16, Charsets.US_ASCII).startsWith("SQLite format 3"))
        val text = bytes.toString(Charsets.ISO_8859_1)
        assertFalse("seeded names must not appear in the file", text.contains("Cash on Hand") || text.contains("book_currency"))
        ctx.deleteDatabase(name)
    }
}
