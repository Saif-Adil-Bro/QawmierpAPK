package com.qawmierp.apk

import com.qawmierp.apk.core.storage.ServerUrlPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerUrlPolicyTest {
    @Test
    fun `production and staging hosts are allowed`() {
        assertTrue(ServerUrlPolicy.isAllowed("https://api.qawmierp.shop/api/mobile/"))
        assertTrue(ServerUrlPolicy.isAllowed("https://muse-test.qawmierp.shop/api/mobile/"))
        assertTrue(ServerUrlPolicy.isAllowed("https://qawmierp-staging.netlify.app/api/mobile/"))
    }

    @Test
    fun `foreign or insecure hosts are rejected`() {
        assertFalse(ServerUrlPolicy.isAllowed("https://evil.example.com/api/mobile/"))
        assertFalse(ServerUrlPolicy.isAllowed("https://qawmierp.shop.evil.com/api/mobile/"))
        assertFalse(ServerUrlPolicy.isAllowed("http://api.qawmierp.shop/api/mobile/"))
        assertFalse(ServerUrlPolicy.isAllowed(""))
        assertFalse(ServerUrlPolicy.isAllowed(null))
        assertFalse(ServerUrlPolicy.isAllowed("not a url"))
    }
}
