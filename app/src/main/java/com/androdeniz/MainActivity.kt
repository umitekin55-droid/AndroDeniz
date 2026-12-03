
package com.androdeniz

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.text.InputType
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
    private lateinit var password: EditText
    private lateinit var ssl: CheckBox
    private lateinit var chat: TextView
    private lateinit var message: EditText
    private lateinit var connect: Button
    private lateinit var status: TextView

    @Volatile private var socket: Socket? = null
    @Volatile private var writer: PrintWriter? = null
    @Volatile private var connected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(8, 15, 30)
        window.navigationBarColor = Color.rgb(8, 15, 30)
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 10, 14, 8)
            setBackgroundColor(Color.rgb(8, 15, 30))
        }

        val title = TextView(this).apply {
            text = "🌊 ANDRODENİZ"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 12)
        }
        root.addView(title)

        server = field("Sunucu adresi", "irc.example.net")
        port = field("Port", "6667", true)
        nick = field("Nick / Rumuz", "AndroDeniz")
        channel = field("Kanal", "#sohbet")
        password = field("Sunucu şifresi (isteğe bağlı)", "")
        password.inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD

        root.addView(server)
        root.addView(port)
        root.addView(nick)
        root.addView(channel)
        root.addView(password)

        ssl = CheckBox(this).apply {
            text = "SSL bağlantısı kullan"
            setTextColor(Color.WHITE)
            buttonTintList = android.content.res.ColorStateList.valueOf(
                Color.CYAN
            )
        }
        root.addView(ssl)

        status = TextView(this).apply {
            text = "● Bağlantı kesildi"
            setTextColor(Color.LTGRAY)
            textSize = 13f
            setPadding(4, 5, 4, 5)
        }
        root.addView(status)

        connect = Button(this).apply {
            text = "BAĞLAN"
            setOnClickListener {
                if (connected) disconnect()
                else connectServer()
            }
        }
        root.addView(connect)

        chat = TextView(this).apply {
            text = "AndroDeniz'e hoş geldin!\nSunucu bilgilerini girip bağlanabilirsin."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(10, 10, 10, 10)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(chat)
        }

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        message = EditText(this).apply {
            hint = "Mesajını yaz..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            textSize = 15f
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
            setBackgroundColor(Color.rgb(25, 38, 58))
            setPadding(12, 8, 12, 8)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_SEND) {
                    sendMessage()
                    true
                } else false
            }
        }

        row.addView(
            message,
            LinearLayout.LayoutParams(0, 55, 1f)
        )

        val send = Button(this).apply {
            text = "GÖNDER"
            setOnClickListener { sendMessage() }
        }
        row.addView(send)

        root.addView(row)
        setContentView(root)
    }

    private fun field(
        hintText: String,
        value: String,
        numeric: Boolean = false
    ): EditText {
        return EditText(this).apply {
            hint = hintText
            setText(value)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            textSize = 14f
            singleLine = true
            inputType = if (numeric)
                InputType.TYPE_CLASS_NUMBER
            else
                InputType.TYPE_CLASS_TEXT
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
        val pass = password.text.toString()

        if (host.isEmpty() || portNumber == null ||
            portNumber !in 1..65535 || username.isEmpty()) {
            log("Sunucu, geçerli port ve nick gerekli.")
            return
        }

        connect.isEnabled = false
        log("Sunucuya bağlanılıyor...")

        Thread {
            try {
                val newSocket = if (ssl.isChecked) {
                    SSLSocketFactory.getDefault().createSocket(
                        host, portNumber
                    )
                } else {
                    Socket(host, portNumber)
                }

                socket = newSocket
                writer = PrintWriter(newSocket.getOutputStream(), true)

                if (pass.isNotEmpty()) {
                    writer?.println("PASS $pass")
                }

                writer?.println("NICK $username")
                writer?.println("USER $username 0 * :AndroDeniz")

                connected = true

                runOnUiThread {
                    status.text = "● Bağlanıyor..."
                    connect.text = "BAĞLANTIYI KES"
                    connect.isEnabled = true
                }

                val reader = BufferedReader(
                    InputStreamReader(newSocket.getInputStream())
                )

                while (connected) {
                    val line = reader.readLine() ?: break

                    if (line.startsWith("PING ")) {
                        writer?.println(
                            "PONG " + line.substring(5)
                        )
                    } else {
                        log(line)

                        if (line.contains(" 001 ")) {
                            if (room.isNotEmpty()) {
                                writer?.println("JOIN $room")
                            }

                            runOnUiThread {
                                status.text = "● Bağlandı"
                            }
                        }
                    }
                }

            } catch (e: Exception) {
                log("Bağlantı hatası: ${e.message}")
            } finally {
                connected = false
                try {
                    socket?.close()
                } catch (_: Exception) {}

                socket = null
                writer = null

                runOnUiThread {
                    status.text = "● Bağlantı kesildi"
                    connect.text = "BAĞLAN"
                    connect.isEnabled = true
                }
            }
        }.start()
    }

    private fun sendMessage() {
        val text = message.text.toString().trim()
        val room = channel.text.toString().trim()

        if (text.isEmpty()) return

        if (!connected) {
            log("Önce sunucuya bağlanmalısın.")
            return
        }

        if (room.isEmpty()) {
            log("Önce kanal bilgisi gir.")
            return
        }

        writer?.println("PRIVMSG $room :$text")
        log("<${nick.text}> $text")
        message.text.clear()
    }

    private fun disconnect() {
        connected = false

        try {
            writer?.println("QUIT :AndroDeniz")
            socket?.close()
        } catch (_: Exception) {}

        status.text = "● Bağlantı kesildi"
        connect.text = "BAĞLAN"
        log("Bağlantı kesildi.")
    }

    override fun onDestroy() {
        connected = false
        try {
            socket?.close()
        } catch (_: Exception) {}
        super.onDestroy()
    }
}
