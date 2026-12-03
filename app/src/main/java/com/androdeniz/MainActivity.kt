package com.androdeniz

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import java.net.Socket
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import javax.net.ssl.SSLSocketFactory

class MainActivity : Activity() {

    private lateinit var server: EditText
    private lateinit var port: EditText
    private lateinit var nick: EditText
    private lateinit var channel: EditText
    private lateinit var chat: TextView
    private lateinit var message: EditText
    private lateinit var connect: Button

    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    @Volatile private var connected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(8,15,30)
        window.navigationBarColor = Color.rgb(8,15,30)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(15,15,15,15)
        layout.setBackgroundColor(Color.rgb(8,15,30))

        val title = TextView(this)
        title.text = "🌊 AndroDeniz"
        title.textSize = 27f
        title.gravity = Gravity.CENTER
        title.setTextColor(Color.WHITE)
        layout.addView(title)

        server = field("Sunucu adresi", "irc.example.net")
        port = field("Port", "6667")
        nick = field("Rumuz", "AndroDeniz")
        channel = field("Kanal", "#sohbet")

        layout.addView(server)
        layout.addView(port)
        layout.addView(nick)
        layout.addView(channel)

        connect = Button(this)
        connect.text = "BAĞLAN"
        connect.setOnClickListener {
            if (connected) disconnect()
            else connectServer()
        }
        layout.addView(connect)

        chat = TextView(this)
        chat.text = "AndroDeniz'e hoş geldin!"
        chat.textSize = 15f
        chat.setTextColor(Color.WHITE)
        chat.setPadding(8,8,8,8)

        val scroll = ScrollView(this)
        scroll.addView(chat)
        layout.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))

        val row = LinearLayout(this)
        message = field("Mesaj yaz...", "")
        row.addView(message, LinearLayout.LayoutParams(0,-2,1f))

        val send = Button(this)
        send.text = "GÖNDER"
        send.setOnClickListener { sendMessage() }
        row.addView(send)

        layout.addView(row)
        setContentView(layout)
    }

    private fun field(hintText: String, value: String): EditText {
        return EditText(this).apply {
            hint = hintText
            setText(value)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setSingleLine(true)
        }
    }

    private fun log(text: String) {
        runOnUiThread {
            chat.append("\n$text")
        }
    }

    private fun connectServer() {
        val host = server.text.toString().trim()
        val portNumber = port.text.toString().toIntOrNull()
        val username = nick.text.toString().trim()
        val room = channel.text.toString().trim()

        if (host.isEmpty() || portNumber == null || username.isEmpty()) {
            log("Sunucu, port ve rumuz gerekli.")
            return
        }

        connect.isEnabled = false
        log("Bağlanılıyor...")

        Thread {
            try {
                socket = Socket(host, portNumber)
                writer = PrintWriter(socket!!.getOutputStream(), true)

                connected = true

                writer?.println("NICK $username")
                writer?.println("USER $username 0 * :AndroDeniz")

                runOnUiThread {
                    connect.text = "BAĞLANTIYI KES"
                    connect.isEnabled = true
                }

                val reader = BufferedReader(
                    InputStreamReader(socket!!.getInputStream())
                )

                while (connected) {
                    val line = reader.readLine() ?: break

                    if (line.startsWith("PING ")) {
                        writer?.println("PONG " + line.substring(5))
                    } else {
                        log(line)

                        if (line.contains(" 001 ")) {
                            if (room.isNotEmpty()) {
                                writer?.println("JOIN $room")
                            }
                        }
                    }
                }

            } catch (e: Exception) {
                log("Bağlantı hatası: ${e.message}")
            } finally {
                connected = false
                try { socket?.close() } catch (_: Exception) {}
                runOnUiThread {
                    connect.text = "BAĞLAN"
                    connect.isEnabled = true
                }
            }
        }.start()
    }

    private fun sendMessage() {
        val text = message.text.toString().trim()
        val room = channel.text.toString().trim()

        if (!connected) {
            log("Önce sunucuya bağlanmalısın.")
            return
        }

        if (text.isNotEmpty() && room.isNotEmpty()) {
            writer?.println("PRIVMSG $room :$text")
            log("<${nick.text}> $text")
            message.text.clear()
        }
    }

    private fun disconnect() {
        connected = false
        try {
            writer?.println("QUIT :AndroDeniz")
            socket?.close()
        } catch (_: Exception) {}

        connect.text = "BAĞLAN"
        log("Bağlantı kesildi.")
    }
}
