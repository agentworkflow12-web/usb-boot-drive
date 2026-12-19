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


## One tap install

App mein ONE TAP button hai: ISO ko CD-ROM mode mein mount karta hai aur cable lagne par
khud mount karne ka option bhi hai.

Laptop ki taraf sirf ek kaam rehta hai: on karte waqt boot menu se USB CD-ROM chunna.
Uske baad Windows setup khud chalta hai, agar ISO unattended ho.

Unattended ISO banane ke liye `tools/build-unattended-iso.sh` aur `tools/autounattend.xml`
istemal karain. Yeh disk 0 wipe kar ke Windows install karta hai aur seedha desktop par le aata hai.

## Note

Phone laptop ko control nahi kar sakta, woh sirf storage deta hai. Is liye boot menu se
USB ek dafa chunna parta hai. Windows ki activation ke liye genuine key chahiye.


## Windows 10 full auto install

1. Microsoft se Windows 10 ki ISO download karain (5-6 GB).
2. App mein ISO chunain.
3. "WINDOWS 10: full auto install" dabayein.

App do disks banata hai: ISO CD-ROM ke tor par, aur ek chhoti answer disk jis par
autounattend.xml hota hai. Windows Setup boot par khud usay parh leta hai, is liye ISO
ko edit karne ki zaroorat nahi.

Nateeja: disk 0 wipe, Windows install, OOBE skip, user "user" admin ke tor par, seedha desktop.
Laptop ki taraf sirf boot menu se USB CD-ROM chunna reh jata hai.
