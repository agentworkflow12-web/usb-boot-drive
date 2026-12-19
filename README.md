# USB Boot Drive

Phone ko USB drive ya CD-ROM bana kar Chromebook ya PC se boot karne ke liye.

## Kya karta hai

- Phone ki storage se `.iso` ya `.img` file chun kar mount karta hai
- Computer ko asli USB disk ya CD-ROM dikhta hai, MTP nahi
- Chromebook ya PC us se boot kar sakta hai, Windows repair ya ChromeOS recovery ke liye

## Zaroorat

- Android 8 ya us se upar
- Root: Magisk, KernelSU ya APatch
- Kernel mein USB gadget mass storage support

## Build

GitHub Actions khud APK bana deta hai. Actions tab mein latest run kholain aur
`usb-boot-drive-apk` artifact download karain.

Ya apne computer par:

```
gradle assembleDebug
```

## Istemal

1. App kholain, root grant karain
2. Diagnostics se check karain ke UDC aur configfs mojood hain
3. ISO chunain
4. MOUNT dabayein
5. Cable se device lagayein aur boot menu se USB select karain

## Note

Root ke bina yeh kaam nahi karta, kyunki kernel USB gadget configfs root ke baghair
access nahi deta. Windows ki activation alag maamla hai, yeh app sirf boot media deta hai.
