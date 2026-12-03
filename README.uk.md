# GrutFix (Xposed-модуль для Telegram)

> **[🇬🇧 English version](README.md)**

Модуль для офіційного клієнта Telegram на базі сучасного **libxposed API 102** (за архітектурою TGSpeed+ / AyuGram / NoAdsTelegram) із вбудованим меню налаштувань **«grut-fix»** прямо всередині Telegram.

---

## 🚀 Можливості

1. **🗑️ Анти-видалення повідомлень (Anti-Delete):**
   - Перехоплює події `TL_updateDeleteMessages` та `TL_updateDeleteChannelMessages`.
   - Повідомлення не зникають із чату, навіть якщо співрозмовник видалив їх «для всіх».
2. **🔓 Обхід заборони на збереження та копіювання (No-Forwards Bypass):**
   - Дозволяє пересилання, копіювання тексту та збереження фото/відео в галерею з каналів із забороною (`noforwards`).
3. **📸 Зняття заборони на скріншоти скрізь (`FLAG_SECURE` Bypass):**
   - Перехоплює виклики `Window.setFlags` та `addFlags` на рівні всього додатку Telegram.
   - Дозволяє робити скріншоти та запис екрана в секретних чатах, зникаючих медіа та захищених каналах.
4. **🛑 Блокування реклами (AdBlock):**
   - Блокує спонсоровані повідомлення в каналах (`ChatActivity.addSponsoredMessages`, `MessagesController.getSponsoredMessages`).
5. **👻 Режим привида (Ghost Mode):**
   - **Ghost Typing:** приховує статус «друкує…».
   - **Ghost Stories:** приховує перегляд чужих історій.
   - **Ghost Read:** перемикач відключення надсилання статусу прочитання повідомлень.
6. **⭐ Локальний Telegram Premium:**
   - Розблоковує завантаження історій, преміум-іконки та елементи інтерфейсу на клієнті.
7. **⏳ Збереження зникаючих медіа:**
   - Вимикає самознищення фото та відео із секретних чатів.

---

## ⚙️ Налаштування в Telegram

Пункт **«grut-fix»** автоматично вбудовується в **Налаштування Telegram** під розділом *«Дані та пам'ять»* — відкривається BottomSheet-панель із тумблерами, які застосовуються **миттєво** без перезапуску додатку.

---

## 🛠️ Збірка та встановлення (LSPosed / Vector)

1. **Збірка через термінал:**
   ```bash
   ./gradlew assembleRelease
   ```
   Готовий APK: `app/build/outputs/apk/release/app-release.apk`
2. **Встановлення Xposed (Vector):**
   - Рекомендований форк LSPosed: **[Vector v2.2 (3080)](https://github.com/JingMatrix/Vector/releases/download/v2.2/Vector-v2.2-3080-Release.zip)**
3. **Активація модуля:**
   - Встановіть `app-release.apk`.
   - У **Vector / LSPosed** увімкніть модуль **GrutFix**.
   - Відмітьте область застосування (Scope): **`org.telegram.messenger`** (офіційний Telegram / Direct APK / Beta).
   - Примусово зупиніть Telegram (*Force Stop*) та запустіть його знову.
