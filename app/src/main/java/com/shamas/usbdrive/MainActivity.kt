package com.shamas.usbdrive

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

class MainActivity : Activity() {

    private val ui = Handler(Looper.getMainLooper())
    private lateinit var statusView: TextView
    private lateinit var pathView: TextView
    private lateinit var logView: TextView
    private lateinit var cdromBox: CheckBox
    private var imagePath: String? = null

    private val pickCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 72, 48, 48)
            setBackgroundColor(Color.parseColor("#0E1116"))
        }

        col.addView(TextView(this).apply {
            text = "USB Boot Drive"
            setTextColor(Color.WHITE)
            textSize = 24f
            setTypeface(Typeface.DEFAULT_BOLD)
        })

        statusView = TextView(this).apply {
            text = "Root check..."
            setTextColor(Color.parseColor("#9AA4B2"))
            textSize = 13f
            setPadding(0, 16, 0, 28)
        }
        col.addView(statusView)

        pathView = TextView(this).apply {
            text = "Image: none selected"
            setTextColor(Color.parseColor("#C7D0DB"))
            textSize = 13f
            setPadding(0, 0, 0, 20)
        }
        col.addView(pathView)

        col.addView(makeButton("Choose ISO / IMG from phone") { pickImage() })
        col.addView(makeButton("Enter file path manually") { enterPath() })

        cdromBox = CheckBox(this).apply {
            text = "ISO / CD-ROM mode"
            isChecked = true
            setTextColor(Color.parseColor("#C7D0DB"))
            setPadding(0, 28, 0, 28)
        }
        col.addView(cdromBox)

        col.addView(makeButton("MOUNT as USB drive") { mount() })
        col.addView(makeButton("Eject") { eject() })
        col.addView(makeButton("Diagnostics") { diagnostics() })

        logView = TextView(this).apply {
            setTextColor(Color.parseColor("#7CE38B"))
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setPadding(0, 28, 0, 28)
        }

        val scroll = ScrollView(this).apply {
            addView(logView)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        col.addView(scroll)

        setContentView(col)
        checkEnvironment()
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            setOnClickListener { action() }
        }

    private fun log(message: String) {
        ui.post {
            logView.append(if (logView.text.isNullOrEmpty()) message else "\n" + message)
        }
    }

    private fun background(block: () -> Unit) {
        Thread(block).start()
    }

    private fun checkEnvironment() = background {
        val id = RootShell.run("id", 20)
        val rooted = id.contains("uid=0")
        val udc = RootShell.run("ls /sys/class/udc 2>/dev/null", 20)
        val gadget = RootShell.run("ls /sys/kernel/config/usb_gadget 2>/dev/null", 20)

        ui.post {
            statusView.text = buildString {
                append(if (rooted) "Root: granted" else "Root: NOT granted")
                append("    UDC: ").append(udc.ifBlank { "none" })
                append("\nconfigfs gadget: ").append(gadget.ifBlank { "not available" })
            }
            if (!rooted) {
                log("Root nahi mila. Magisk ya KernelSU se root dein, warna mount nahi hoga.")
            }
        }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, pickCode)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri: Uri = data?.data ?: return
        if (requestCode == pickCode && resultCode == RESULT_OK) {
            copyImage(uri)
        }
    }

    private fun copyImage(uri: Uri) = background {
        try {
            var name = "image.img"
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) {
                    name = cursor.getString(index) ?: name
                }
            }

            val dir = File(getExternalFilesDir(null), "images")
            dir.mkdirs()
            val out = File(dir, name)

            log("Copying " + name + " ...")
            contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { output ->
                    input.copyTo(output, 1 shl 20)
                }
            }

            imagePath = out.absolutePath
            ui.post { pathView.text = "Image: " + out.absolutePath }
            log("Ready: " + out.absolutePath + "  (" + (out.length() / (1024 * 1024)) + " MB)")
        } catch (e: Exception) {
            log("Copy failed: " + (e.message ?: "unknown"))
        }
    }

    private fun enterPath() {
        val input = EditText(this).apply {
            hint = "/sdcard/Download/windows.iso"
            setText(imagePath ?: "")
        }
        AlertDialog.Builder(this)
            .setTitle("Image ka poora path")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isNotEmpty()) {
                    imagePath = value
                    pathView.text = "Image: " + value
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun mount() {
        val path = imagePath
        if (path == null) {
            Toast.makeText(this, "Pehle image chunain", Toast.LENGTH_SHORT).show()
            return
        }
        val cdrom = cdromBox.isChecked
        log("Mounting " + (if (cdrom) "as CD-ROM" else "as USB stick") + " ...")
        background {
            val result = UsbGadget.mount(path, cdrom)
            log(result.ifBlank { "(no output)" })
            if (result.contains("MOUNTED")) {
                log("Ab cable lagayein, Chromebook ke boot menu se USB drive select karain.")
            }
        }
    }

    private fun eject() {
        log("Ejecting ...")
        background { log(UsbGadget.eject()) }
    }

    private fun diagnostics() {
        log("Running diagnostics ...")
        background { log(UsbGadget.diagnostics()) }
    }
}
