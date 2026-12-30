@file:Suppress("InvalidPackageDeclaration")

package archfixtures.policy

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.client.RestClient
import java.io.InputStream
import java.net.URL
import java.net.http.HttpClient

class RestClientUser {
    fun create(): RestClient = RestClient.create()
}

class JdkHttpClientUser {
    fun create(): HttpClient = HttpClient.newHttpClient()
}

class RawUrlUser {
    fun open(url: URL): InputStream = url.openStream()
}

class KotlinUrlUser {
    fun read(url: URL): String = url.readText()
}

class HttpTypesOnly {
    fun respond(): ResponseEntity<HttpStatus> = ResponseEntity.ok(HttpStatus.OK)
}
