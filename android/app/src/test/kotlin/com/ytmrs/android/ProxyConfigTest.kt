package com.ytmrs.android

import com.ytmrs.android.auth.parseProxySpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.InetSocketAddress

class ProxyConfigTest {
    @Test fun parseProxySpec_parsesHostPortAndScheme() {
        val p = parseProxySpec("127.0.0.1:8080")!!
        assertEquals("127.0.0.1", (p.address() as InetSocketAddress).hostString)
        assertEquals(8080, (p.address() as InetSocketAddress).port)
        assertNull(parseProxySpec(""))
        assertNull(parseProxySpec(null))
    }

    @Test fun parseProxySpec_acceptsSchemeAndDefaultPort() {
        val p = parseProxySpec("http://proxy.local")!!
        assertEquals("proxy.local", (p.address() as InetSocketAddress).hostString)
        assertEquals(80, (p.address() as InetSocketAddress).port)
    }
}
