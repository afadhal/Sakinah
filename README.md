# Sakinah on iPhone (and any phone)

Sakinah – Du’a & Salah · Created and designed by Fadhal Abdullahi

Apple only lets apps into the App Store after review, so on iPhone Sakinah installs as a web app:
you host these files once, then add the page to your Home Screen. It then opens full screen with
its own icon, works offline, and uses GPS for prayer times.

## 1. Put the files online (free, once) – GitHub Pages
1. Sign in at github.com (create a free account if needed).
2. Tap **+ › New repository**, name it `sakinah`, choose **Public**, tap **Create repository**.
3. Tap **uploading an existing file** (or **Add file › Upload files**) and upload ALL files from this
   folder: `index.html`, `manifest.webmanifest`, `sw.js` and the four `icon-…png` files. Tap **Commit changes**.
4. Open **Settings › Pages**. Under *Build and deployment* choose **Deploy from a branch**,
   branch **main**, folder **/ (root)**, then **Save**.
5. After about a minute your app is at `https://YOUR-USERNAME.github.io/sakinah/`.

(Any HTTPS host works too, for example Netlify or Cloudflare Pages. HTTPS is required for GPS and offline use.)

## 2. Install on the iPhone
1. Open the link in **Safari** (not Chrome or another browser).
2. Tap the **Share** button, then **Add to Home Screen**, then **Add**.
3. Open Sakinah from the Home Screen once while online, and allow **Location** when asked.
   From then on it works offline.

## 3. Reminders on iPhone
In Sakinah open **Fasting › Add both to iPhone Calendar** and tap **Add All**. You get a weekly
alert on Sunday and Wednesday at 21:00 (fast tomorrow) and on Monday and Thursday at Maghrib
(iftar du’a).

## Live compass
In **Qibla**, tap **Turn on live compass** and allow motion access.

## Updating
Replace `index.html` in the repository, then change `VERSION` in `sw.js` (for example to
`sakinah-v2.1`) so phones download the new version.
