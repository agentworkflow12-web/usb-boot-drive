package com.shamas.usbdrive

import java.io.File
import java.io.RandomAccessFile

/**
 * Chhoti FAT16 disk image banati hai jis par sirf autounattend.xml hota hai.
 * Windows Setup boot ke waqt removable drives par autounattend.xml dhoondta hai,
 * is liye ISO ko chherne ki zaroorat nahi parti.
 */
object AnswerDisk {

    private const val BPS = 512
    private const val TOTAL_SECTORS = 16384
    private const val RESERVED = 1
    private const val NUM_FATS = 2
    private const val FAT_SECTORS = 64
    private const val ROOT_ENTRIES = 512
    private const val ROOT_SECTORS = ROOT_ENTRIES * 32 / BPS
    private const val FAT_START = RESERVED
    private const val ROOT_START = RESERVED + NUM_FATS * FAT_SECTORS
    private const val DATA_START = ROOT_START + ROOT_SECTORS

    private val SHORT_NAME = byteArrayOf(
        'A'.code.toByte(), 'U'.code.toByte(), 'T'.code.toByte(), 'O'.code.toByte(),
        'U'.code.toByte(), 'N'.code.toByte(), '~'.code.toByte(), '1'.code.toByte(),
        'X'.code.toByte(), 'M'.code.toByte(), 'L'.code.toByte()
    )

    val XML: String = """<?xml version="1.0" encoding="utf-8"?>
<unattend xmlns="urn:schemas-microsoft-com:unattend">
  <settings pass="windowsPE">
    <component name="Microsoft-Windows-International-Core-WinPE" processorArchitecture="amd64" publicKeyToken="31bf3856ad364e35" language="neutral" versionScope="nonSxS">
      <SetupUILanguage><UILanguage>en-US</UILanguage></SetupUILanguage>
      <InputLocale>en-US</InputLocale>
      <SystemLocale>en-US</SystemLocale>
      <UILanguage>en-US</UILanguage>
      <UserLocale>en-US</UserLocale>
    </component>
    <component name="Microsoft-Windows-Setup" processorArchitecture="amd64" publicKeyToken="31bf3856ad364e35" language="neutral" versionScope="nonSxS">
      <DiskConfiguration>
        <Disk wcm:action="add" xmlns:wcm="http://schemas.microsoft.com/WMIConfig/2002/State">
          <DiskID>0</DiskID>
          <WillWipeDisk>true</WillWipeDisk>
          <CreatePartitions>
            <CreatePartition wcm:action="add"><Order>1</Order><Type>EFI</Type><Size>300</Size></CreatePartition>
            <CreatePartition wcm:action="add"><Order>2</Order><Type>MSR</Type><Size>16</Size></CreatePartition>
            <CreatePartition wcm:action="add"><Order>3</Order><Type>Primary</Type><Extend>true</Extend></CreatePartition>
          </CreatePartitions>
          <ModifyPartitions>
            <ModifyPartition wcm:action="add"><Order>1</Order><PartitionID>1</PartitionID><Format>FAT32</Format><Label>System</Label></ModifyPartition>
            <ModifyPartition wcm:action="add"><Order>2</Order><PartitionID>3</PartitionID><Format>NTFS</Format><Label>Windows</Label><Letter>C</Letter></ModifyPartition>
          </ModifyPartitions>
        </Disk>
      </DiskConfiguration>
      <ImageInstall>
        <OSImage>
          <InstallFrom>
            <MetaData wcm:action="add" xmlns:wcm="http://schemas.microsoft.com/WMIConfig/2002/State">
              <Key>/IMAGE/INDEX</Key><Value>1</Value>
            </MetaData>
          </InstallFrom>
          <InstallTo><DiskID>0</DiskID><PartitionID>3</PartitionID></InstallTo>
        </OSImage>
      </ImageInstall>
      <UserData>
        <AcceptEula>true</AcceptEula>
        <ProductKey><WillShowUI>Never</WillShowUI></ProductKey>
      </UserData>
    </component>
  </settings>
  <settings pass="specialize">
    <component name="Microsoft-Windows-Shell-Setup" processorArchitecture="amd64" publicKeyToken="31bf3856ad364e35" language="neutral" versionScope="nonSxS">
      <ComputerName>PC-CLIENT</ComputerName>
      <TimeZone>Pakistan Standard Time</TimeZone>
    </component>
  </settings>
  <settings pass="oobeSystem">
    <component name="Microsoft-Windows-Shell-Setup" processorArchitecture="amd64" publicKeyToken="31bf3856ad364e35" language="neutral" versionScope="nonSxS">
      <OOBE>
        <HideEULAPage>true</HideEULAPage>
        <HideLocalAccountScreen>true</HideLocalAccountScreen>
        <HideOEMRegistrationScreen>true</HideOEMRegistrationScreen>
        <HideOnlineAccountScreens>true</HideOnlineAccountScreens>
        <HideWirelessSetupInOOBE>true</HideWirelessSetupInOOBE>
        <ProtectYourPC>3</ProtectYourPC>
      </OOBE>
      <UserAccounts>
        <LocalAccounts>
          <LocalAccount wcm:action="add" xmlns:wcm="http://schemas.microsoft.com/WMIConfig/2002/State">
            <Name>user</Name>
            <Group>Administrators</Group>
            <Password><Value></Value><PlainText>true</PlainText></Password>
          </LocalAccount>
        </LocalAccounts>
      </UserAccounts>
      <AutoLogon>
        <Enabled>true</Enabled>
        <Username>user</Username>
        <Password><Value></Value><PlainText>true</PlainText></Password>
        <LogonCount>2</LogonCount>
      </AutoLogon>
    </component>
  </settings>
</unattend>
"""

    fun create(target: File): File {
        val xml = XML.toByteArray(Charsets.UTF_8)
        target.parentFile?.mkdirs()
        val raf = RandomAccessFile(target, "rw")
        try {
            raf.setLength((TOTAL_SECTORS * BPS).toLong())
            raf.seek(0)
            raf.write(bootSector())
            val fat = fatTable(xml.size)
            raf.seek((FAT_START * BPS).toLong())
            raf.write(fat)
            raf.seek(((FAT_START + FAT_SECTORS) * BPS).toLong())
            raf.write(fat)
            raf.seek((DATA_START * BPS).toLong())
            raf.write(xml)
            raf.seek((ROOT_START * BPS).toLong())
            raf.write(rootDir(xml.size))
        } finally {
            raf.close()
        }
        return target
    }

    private fun bootSector(): ByteArray {
        val bs = ByteArray(BPS)
        bs[0] = 0xEB.toByte(); bs[1] = 0x3C; bs[2] = 0x90.toByte()
        val oem = "MSDOS5.0".toByteArray(Charsets.US_ASCII)
        oem.copyInto(bs, 3)
        put16(bs, 0x0B, BPS)
        bs[0x0D] = 1
        put16(bs, 0x0E, RESERVED)
        bs[0x10] = NUM_FATS.toByte()
        put16(bs, 0x11, ROOT_ENTRIES)
        put16(bs, 0x13, TOTAL_SECTORS)
        bs[0x15] = 0xF8.toByte()
        put16(bs, 0x16, FAT_SECTORS)
        put16(bs, 0x18, 32)
        put16(bs, 0x1A, 64)
        put32(bs, 0x1C, 0)
        put32(bs, 0x20, 0)
        bs[0x24] = 0x80.toByte()
        bs[0x26] = 0x29
        put32(bs, 0x27, 0x12345678)
        "ANSWER     ".toByteArray(Charsets.US_ASCII).copyInto(bs, 0x2B)
        "FAT16   ".toByteArray(Charsets.US_ASCII).copyInto(bs, 0x36)
        bs[0x1FE] = 0x55
        bs[0x1FF] = 0xAA.toByte()
        return bs
    }

    private fun fatTable(size: Int): ByteArray {
        val fat = ByteArray(FAT_SECTORS * BPS)
        put16(fat, 0, 0xFFF8.toInt())
        put16(fat, 2, 0xFFFF)
        val clusters = (size + BPS - 1) / BPS
        for (k in 0 until clusters) {
            val value = if (k == clusters - 1) 0xFFFF else (2 + k + 1)
            put16(fat, (2 + k) * 2, value)
        }
        return fat
    }

    private fun rootDir(size: Int): ByteArray {
        val longEntries = longNameEntries("autounattend.xml")
        val out = ByteArray((longEntries.size + 1) * 32)
        var offset = 0
        for (entry in longEntries) {
            entry.copyInto(out, offset)
            offset += 32
        }
        shortEntry(size).copyInto(out, offset)
        return out
    }

    private fun longNameEntries(name: String): List<ByteArray> {
        val codes = ArrayList<Int>()
        for (ch in name) codes.add(ch.code)
        codes.add(0)
        while (codes.size % 13 != 0) codes.add(0xFFFF)

        val count = codes.size / 13
        val cs = checksum(SHORT_NAME)
        val list = ArrayList<ByteArray>()

        for (i in count downTo 1) {
            val entry = ByteArray(32)
            entry[0] = (if (i == count) (i or 0x40) else i).toByte()
            entry[11] = 0x0F
            entry[13] = cs.toByte()
            val start = (i - 1) * 13
            for (k in 0 until 5) put16(entry, 1 + k * 2, codes[start + k])
            for (k in 0 until 6) put16(entry, 14 + k * 2, codes[start + 5 + k])
            put16(entry, 28, codes[start + 11])
            put16(entry, 30, codes[start + 12])
            list.add(entry)
        }
        return list
    }

    private fun shortEntry(size: Int): ByteArray {
        val entry = ByteArray(32)
        SHORT_NAME.copyInto(entry, 0)
        entry[11] = 0x20
        put16(entry, 26, 2)
        put32(entry, 28, size)
        return entry
    }

    private fun checksum(name: ByteArray): Int {
        var sum = 0
        for (b in name) {
            sum = (((sum shr 1) or ((sum and 1) shl 7)) + (b.toInt() and 0xFF)) and 0xFF
        }
        return sum
    }

    private fun put16(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun put32(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
