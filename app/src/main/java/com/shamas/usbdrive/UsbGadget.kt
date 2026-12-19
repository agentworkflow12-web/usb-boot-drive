package com.shamas.usbdrive

object UsbGadget {

    private const val GADGET = "/sys/kernel/config/usb_gadget/g1"

    fun mount(imagePath: String, cdrom: Boolean): String {
        val cd = if (cdrom) 1 else 0
        val script = """
            mount -t configfs none /sys/kernel/config 2>/dev/null

            for g in /sys/kernel/config/usb_gadget/*; do
              if [ -e "${'$'}g/UDC" ]; then echo "" > "${'$'}g/UDC" 2>/dev/null; fi
            done

            mkdir -p $GADGET
            echo 0x1d6b > $GADGET/idVendor
            echo 0x0104 > $GADGET/idProduct
            mkdir -p $GADGET/strings/0x409
            echo 0123456789 > $GADGET/strings/0x409/serialnumber
            echo Shamas > $GADGET/strings/0x409/manufacturer
            echo "USB Boot Drive" > $GADGET/strings/0x409/product
            mkdir -p $GADGET/configs/c.1
            mkdir -p $GADGET/functions/mass_storage.0

            echo $cd > $GADGET/functions/mass_storage.0/lun.0/cdrom
            echo 0 > $GADGET/functions/mass_storage.0/lun.0/ro
            echo 0 > $GADGET/functions/mass_storage.0/lun.0/removable
            echo 0 > $GADGET/functions/mass_storage.0/lun.0/nofua
            echo '$imagePath' > $GADGET/functions/mass_storage.0/lun.0/file

            ln -sf $GADGET/functions/mass_storage.0 $GADGET/configs/c.1/mass_storage.0

            UDC=${'$'}(ls /sys/class/udc 2>/dev/null | head -1)
            if [ -z "${'$'}UDC" ]; then echo "NO_UDC: kernel has no USB device controller"; exit 1; fi
            echo "${'$'}UDC" > $GADGET/UDC

            echo "MOUNTED on ${'$'}UDC"
            echo "lun file: ${'$'}(cat $GADGET/functions/mass_storage.0/lun.0/file 2>/dev/null)"
        """.trimIndent()

        return RootShell.run(script, 120)
    }

    fun mountInstall(isoPath: String, answerPath: String): String {
        val script = """
            mount -t configfs none /sys/kernel/config 2>/dev/null

            for g in /sys/kernel/config/usb_gadget/*; do
              if [ -e "${'$'}g/UDC" ]; then echo "" > "${'$'}g/UDC" 2>/dev/null; fi
            done

            mkdir -p $GADGET
            echo 0x1d6b > $GADGET/idVendor
            echo 0x0104 > $GADGET/idProduct
            mkdir -p $GADGET/strings/0x409
            echo 0123456789 > $GADGET/strings/0x409/serialnumber
            echo Shamas > $GADGET/strings/0x409/manufacturer
            echo "USB Boot Drive" > $GADGET/strings/0x409/product
            mkdir -p $GADGET/configs/c.1
            mkdir -p $GADGET/functions/mass_storage.0
            mkdir -p $GADGET/functions/mass_storage.0/lun.1

            echo 1 > $GADGET/functions/mass_storage.0/lun.0/cdrom
            echo 0 > $GADGET/functions/mass_storage.0/lun.0/ro
            echo 1 > $GADGET/functions/mass_storage.0/lun.0/removable
            echo '$isoPath' > $GADGET/functions/mass_storage.0/lun.0/file

            echo 0 > $GADGET/functions/mass_storage.0/lun.1/cdrom
            echo 0 > $GADGET/functions/mass_storage.0/lun.1/ro
            echo 1 > $GADGET/functions/mass_storage.0/lun.1/removable
            echo '$answerPath' > $GADGET/functions/mass_storage.0/lun.1/file

            ln -sf $GADGET/functions/mass_storage.0 $GADGET/configs/c.1/mass_storage.0

            UDC=${'$'}(ls /sys/class/udc 2>/dev/null | head -1)
            if [ -z "${'$'}UDC" ]; then echo "NO_UDC: kernel has no USB device controller"; exit 1; fi
            echo "${'$'}UDC" > $GADGET/UDC

            echo "MOUNTED on ${'$'}UDC"
            echo "lun0 (ISO): ${'$'}(cat $GADGET/functions/mass_storage.0/lun.0/file 2>/dev/null)"
            echo "lun1 (answer): ${'$'}(cat $GADGET/functions/mass_storage.0/lun.1/file 2>/dev/null)"
        """.trimIndent()

        return RootShell.run(script, 120)
    }

    fun eject(): String {
        val script = """
            echo "" > $GADGET/functions/mass_storage.0/lun.0/file 2>/dev/null
            echo "" > $GADGET/UDC 2>/dev/null
            rm -f $GADGET/configs/c.1/mass_storage.0 2>/dev/null
            echo "EJECTED"
        """.trimIndent()
        return RootShell.run(script, 60)
    }

    fun diagnostics(): String {
        val script = """
            echo "id: ${'$'}(id)"
            echo "model: ${'$'}(getprop ro.product.model)"
            echo "android: ${'$'}(getprop ro.build.version.release)"
            echo "kernel: ${'$'}(uname -r)"
            echo "--- udc list ---"
            ls /sys/class/udc 2>&1
            echo "--- existing gadgets ---"
            ls /sys/kernel/config/usb_gadget 2>&1
            echo "--- configfs mounted ---"
            mount | grep -c configfs
        """.trimIndent()
        return RootShell.run(script, 40)
    }
}
