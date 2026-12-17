# فراست‌لاین (Frostline)

کلاینت VPN چندسکویی برای **Android و Windows** با تونل واقعی مبتنی بر Hiddify Core و sing-box. این برنامه فقط رابط نمایشی نیست: روی اندروید از سرویس VPN سیستم و روی ویندوز از رابط تونل شبکه استفاده می‌کند.

## قابلیت‌ها

- واردکردن لینک، QR، فایل کانفیگ و اشتراک سرور؛ به‌روزرسانی اشتراک و انتخاب سرور
- پروتکل‌های هستهٔ sing-box شامل VLESS، VMess، Trojan، Shadowsocks (`ss://`)، Hysteria/Hysteria2، TUIC، AnyTLS، Juicity، ShadowTLS/ShadowQUIC، SOCKS، HTTP، SSH، WireGuard/AmneziaWG، OpenVPN، OpenConnect، IKEv2، WARP، Tailscale، MASQUE و تونل‌های DNS
- تونل کامل دستگاه و قواعد مسیریابی؛ انتخاب برنامه‌های عبوری از تونل در Android (Split tunneling)
- نمایش اتصال، تأخیر، ترافیک، لاگ و گروه‌های انتخاب سرور
- رابط فارسی و انگلیسی، تم آبی یخی و تم قرمز، همراه با نشان اژدهای آبی‌ـقرمز

برای اتصال باید لینک یا فایل معتبر سرور خودتان را وارد کنید. این مخزن سرور یا اطلاعات اشتراک ارائه نمی‌کند. در Android هنگام اولین اتصال، مجوز VPN سیستم را تأیید کنید؛ در Windows برای نصب سرویس تونل، دسترسی مدیر لازم است.

## دریافت برنامه

از تب **Actions** در GitHub، اجرای `Frostline builds` را باز کنید و از بخش Artifacts فقط APK متناسب با دستگاه را دریافت کنید: `frostline-android-arm64` برای گوشی‌های امروزی، `frostline-android-armv7` برای دستگاه‌های ۳۲ بیتی قدیمی‌تر، یا `frostline-android-x86_64` برای شبیه‌سازها و دستگاه‌های x86_64. هر بسته فقط APK همان معماری را دارد؛ نسخهٔ یکپارچه حذف شده تا دانلود و نصب به اندازهٔ لازم برای همان دستگاه محدود شود. فایل Windows با نام `frostline-windows-x64` در همان بخش است. فایل‌های آزمایشی با کلید موقت همان اجرای CI امضا می‌شوند؛ برای انتشار پایدار اندروید باید کلید انتشار شخصی پروژه در تنظیمات امن GitHub قرار داده شود.

## ساخت محلی

با Flutter 3.50.1، Android SDK و JDK 17 یا 21:

```bash
CHANNEL=prod make android-prepare
CHANNEL=prod make android-apk-release
```

خروجی APK در `dist/` و `build/app/outputs/` قرار می‌گیرد. ساخت ویندوز روی Windows:

```powershell
$env:CHANNEL = "prod"
make windows-prepare
make windows-validate
```

## منبع و مجوز

فراست‌لاین نسخهٔ تغییرنام‌یافته و پوسته‌سازی‌شدهٔ Hiddify App است؛ کد تونل و پروتکل‌های آن دست‌کاری نشده‌اند. جزئیات نسخه‌های پایه و مجوزها در [UPSTREAM.md](UPSTREAM.md) آمده است. این پروژه تحت GPL-3.0 منتشر می‌شود؛ [متن مجوز](LICENSE.md).
