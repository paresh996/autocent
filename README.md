<a name="top"></a>
<p align="center">
  <a href="https://github.com/paresh996/autocent">
    <img src="banner.png" alt="Autocent" width="160" />
  </a>
</p>
<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-AGPL%20v3-blue" alt="License" /></a>
  <a href="https://developer.android.com/about/versions/oreo/android-8.0"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android" /></a>
  <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF" alt="Kotlin" /></a>
  <a href="https://pennywise.zynth.dev"><img src="https://img.shields.io/badge/Based_on-PennyWise-1976d2" alt="Upstream" /></a>
</p>

## Autocent

A free, open-source Android expense tracker that turns bank SMS and email alerts into a searchable ledger, financial planner, Beancount archives and supports automatic backups. Everything runs on your phone.

> Built on <!-- UPSTREAM_BASE -->PennyWise AI v2.28.0 (`ba58d9ba8`)<!-- /UPSTREAM_BASE -->. Autocent would not exist without [PennyWise](https://pennywise.zynth.dev) by [sarim2000](https://github.com/sarim2000/pennywiseai-tracker) and its contributors. The bank SMS parser engine (<!-- BANKS_SUMMARY -->187 banks across 27 countries<!-- /BANKS_SUMMARY -->), core Room database, base Material 3 UI, and on-device AI setup all come from PennyWise. Autocent is an Android-only AGPL-3.0 fork with no Pro version.

## Why I built Autocent

I used a closed-source SMS expense tracker for years because it parsed alerts well, caught duplicates, and linked refunds. It bothered me that it was closed source and had no Beancount support, no automatic rules, and no lock for sensitive numbers. When I found [PennyWise](https://pennywise.zynth.dev), it covered the core experience in the open, so I built Autocent around it to automate as much as possible, including bank emails (HDFC Bank works out of the box today) and Beancount workflows.

I am a computer engineer who wrote Android apps long before Kotlin existed, and I built Autocent with heavy help from AI while learning Kotlin. Updates and upstream syncs happen when I have time, since AI tokens cost money and this fork has drifted far from upstream. Read the full story on [autocent.paresh.is-cool.dev](https://autocent.paresh.is-cool.dev/why-autocent) or browse the [user guide](https://autocent.paresh.is-cool.dev/guide).


## Screenshots

<details>
<summary>In-app screenshots (light and dark themes)</summary>

<br/>

**Light theme**

<table>
<tr>
<td><img src="screenshots/home-light.png" width="160"/></td>
<td><img src="screenshots/home-scroll-light.png" width="160"/></td>
<td><img src="screenshots/analytics-light.png" width="160"/></td>
<td><img src="screenshots/analytics-scroll-light.png" width="160"/></td>
<td><img src="screenshots/transaction-detail-light.png" width="160"/></td>
<td><img src="screenshots/chat-light.png" width="160"/></td>
</tr>
<tr>
<td align="center">Home</td>
<td align="center">Financial Brain</td>
<td align="center">Analytics</td>
<td align="center">Trends</td>
<td align="center">Details</td>
<td align="center">AI Chat</td>
</tr>
</table>

**Dark theme**

<table>
<tr>
<td><img src="screenshots/home-dark.png" width="160"/></td>
<td><img src="screenshots/home-scroll-dark.png" width="160"/></td>
<td><img src="screenshots/analytics-dark.png" width="160"/></td>
<td><img src="screenshots/account-detail-dark.png" width="160"/></td>
<td><img src="screenshots/accounts-dark.png" width="160"/></td>
<td><img src="screenshots/chat-dark.png" width="160"/></td>
</tr>
<tr>
<td align="center">Home</td>
<td align="center">Financial Brain</td>
<td align="center">Analytics</td>
<td align="center">Account Detail</td>
<td align="center">Accounts</td>
<td align="center">AI Chat</td>
</tr>
</table>

</details>

## How it works

1. Grant read-only SMS access (and optionally email or notification access). No accounts or cloud sign-ups.
2. Autocent extracts the amount, merchant, category, Needs or Wants tag, account, and date on your device.
3. Edit entries in place, link refunds, inspect trends, test purchases with Financial Brain, or export to `.autocent`, Beancount, or CSV.

## What Autocent adds on top of PennyWise

Everything in PennyWise (SMS parsing, multi-currency tracking, budgets, subscriptions, loans, groups, webhooks, on-device AI chat, and MCP relay) is still here. Autocent adds:

- **In-place editing and manual entry**: Edit any field directly on Transaction Details with UNDO, swipe lists to recategorize or split all 5 transaction types, and use a `+ - * / =` calculator bar above the keypad.
- **Refunds, reimbursables, and duplicates**: Link cross-currency refunds and reimbursements, track expected reimbursements with custom-time daily reminders and a Postpone action, tuck matching SMS/Email/Notification/UPI alerts behind a `+N` badge, and lock reconciled ranges with Freeze Periods.
- **Needs vs Wants and Investments**: Every Expense and Credit carries a Needs or Wants tag, with Investment as its own category type (9 sub-categories) and scheduled Tags Review reminders.
- **Financial Brain**: Five budgeting models (including Auto-Adaptive), a rolling Wants Wallet, Wants Debt payoff coach, 7-month emergency runway, sinking funds, and "Can I buy this?" checks.
- **Email sync, rules, and Analytics**: HDFC Bank email parsing (Gmail OAuth, IMAP, or self-hosted Email Bridge), Scrollable Trends and Cumulative charts, and Automatic Rules with OpenStreetMap location radius matching.
- **Privacy vault, Beancount, and backups**: Lock Sensitive Data with a Keystore-encrypted App PIN and one-way Shake Lock, AES-256-GCM `.autocent` backups (still imports legacy `.pennywisebackup`), Google Drive OAuth2 without Play Services, Beancount `.bean` / `.bean.gpg` / `.zip` round-tripping, and automated backup profiles.
- **AI, Demo Mode, and automation**: Multi-model local AI chat (Qwen2.5, Qwen3, Gemma 3), self-hosted MCP relay with Review & Approve Proposals, isolated 12-month Demo Mode, and Tasker/MacroDroid/ADB broadcasts.

Full details live in [docs/FORK_FEATURES.md](docs/FORK_FEATURES.md) and on [autocent.paresh.is-cool.dev](https://autocent.paresh.is-cool.dev).

## Supported banks and countries

The bank SMS parser catalog comes from upstream [PennyWise](https://github.com/sarim2000/pennywiseai-tracker) and its contributors. **HDFC Bank email parsing** is also supported out of the box.

<details>
<summary><b>Show every supported bank, by country</b></summary>

<!-- SUPPORTED_BANKS:START (generated by scripts/update-supported-banks.sh — do not edit by hand) -->
Supporting **187 banks & services** across **27 countries** with **multi-currency** capabilities:

### 🇮🇳 India — INR ₹ (60)
**AU Small Finance Bank**, **Airtel Payments Bank**, **Amazon Pay**, **American Express**, **Axis Bank**, **Bandhan Bank**, **Bank of Baroda**, **Bank of India**, **CRED**, **Canara Bank**, **Cashfree**, **Central Bank of India**, **City Union Bank**, **DBS Bank**, **Department of Post**, **Dhanlaxmi Bank**, **Equitas Small Finance Bank**, **Federal Bank**, **Greater Bank**, **HDFC Bank**, **HDFC Mutual Fund**, **HSBC Bank**, **ICICI Bank**, **IDBI Bank**, **IDFC First Bank**, **India Post Payments Bank**, **Indian Bank**, **Indian Overseas Bank**, **IndusInd Bank**, **JK Bank**, **Jana Small Finance Bank**, **Jio Payments Bank**, **JioPay**, **Jupiter**, **Karnataka Bank**, **Kerala Bank**, **Kerala Gramin Bank**, **Kotak Bank**, **LazyPay**, **NSDL Payments Bank**, **Navi Mutual Fund**, **OneCard**, **PayZapp Wallet**, **PhonePe Wallet**, **Pluxee**, **Punjab & Sind Bank**, **Punjab National Bank**, **SVC Co-operative Bank**, **Saraswat Co-operative Bank**, **Slice**, **South Indian Bank**, **Standard Chartered Bank**, **State Bank of India**, **Suryoday Small Finance Bank**, **Tamilnad Mercantile Bank**, **UCO Bank**, **Union Bank of India**, **Utkarsh Bank**, **West Bengal State Co-operative Bank**, **Yes Bank**

### 🇳🇵 Nepal — NPR ₨ (13)
**Citizens Bank**, **Everest Bank**, **Laxmi Sunrise Bank**, **Lumbini Bikash Bank**, **Machchhapuchchhre Bank**, **Manjushree Finance**, **NMB Bank**, **Nabil Bank**, **Nepal Bank Limited**, **Nepal SBI Bank**, **Prime Commercial Bank**, **Siddhartha Bank**, **Standard Chartered Bank Nepal**

### 🇹🇭 Thailand — THB ฿ (11)
**BAAC**, **Bangkok Bank**, **CIMB Thai**, **Government Savings Bank**, **KTC**, **Kasikorn Bank**, **Krungsri**, **Krungthai Bank**, **Siam Commercial Bank**, **TTB**, **UOB Thailand**

### 🇺🇸 United States — USD $ (10)
**ALECU**, **AdelFi**, **Altana Federal Credit Union**, **Charles Schwab**, **Chase**, **Citi Bank**, **Discover Card**, **Huntington Bank**, **Navy Federal Credit Union**, **Old Hickory Credit Union**

### 🇪🇹 Ethiopia — ETB ብር (9)
**Apollo**, **Awash Bank**, **Bank of Abyssinia**, **Commercial Bank of Ethiopia**, **Dashen Bank**, **Siket Bank**, **Telebirr**, **ZamZam Bank**, **Zemen Bank**

### 🇳🇬 Nigeria — NGN ₦ (9)
**Access Bank**, **GTBank**, **Jaiz Bank**, **Keystone Bank**, **Moniepoint**, **Opay**, **Standard Chartered Bank Nigeria**, **VFD Microfinance Bank**, **Zenith Bank**

### 🇸🇦 Saudi Arabia — SAR ﷼ (9)
**Al Rajhi Bank**, **Alinma Bank**, **Banque Saudi Fransi**, **Barq**, **D360 Bank**, **Mobily Pay**, **SABB**, **STC Bank**, **Saudi National Bank**

### 🇱🇰 Sri Lanka — LKR Rs (7)
**Bank of Ceylon**, **Commercial Bank of Ceylon**, **Hatton National Bank**, **National Development Bank**, **National Savings Bank**, **Nations Trust Bank**, **Sampath Bank**

### 🇹🇿 Tanzania — TZS TSh (7)
**CRDB Bank**, **Diamond Trust Bank**, **M-Pesa Tanzania**, **Mixx by Yas**, **NMB Bank Tanzania**, **Selcom Pesa**, **Tigo Pesa**

### 🇦🇪 UAE — AED د.إ (7)
**Abu Dhabi Commercial Bank**, **Dubai First**, **Emirates Islamic**, **Emirates NBD**, **First Abu Dhabi Bank**, **Liv Bank**, **Mashreq Bank**

### 🇮🇷 Iran — IRR ﷼ (6)
**Bankino**, **Mellat Bank**, **Melli Bank**, **Parsian Bank**, **Pasargad Bank**, **blu Bank**

### 🇧🇩 Bangladesh — BDT ৳ (5)
**BRAC Bank**, **City Bank (Bangladesh)**, **IFIC Bank (Bangladesh)**, **Standard Chartered Bank (Bangladesh)**, **bKash**

### 🇪🇬 Egypt — EGP E£ (5)
**Arab Bank**, **Banque Misr**, **CIB Egypt**, **Mashreq Egypt**, **National Bank of Egypt**

### 🇯🇴 Jordan — JOD JD (5)
**Bank al Etihad**, **Islamic International Arab Bank**, **Jordan Islamic Bank**, **Orange Money**, **Safwa Islamic Bank**

### 🇲🇿 Mozambique — MZN MT (4)
**M-Pesa Mozambique**, **Millennium BIM**, **Standard Bank Mozambique**, **eMola**

### 🇸🇻 El Salvador — USD $ (3)
**Banco Agricola**, **Banco Cuscatlan**, **Banco Promerica**

### 🇪🇺 Eurozone — EUR € (3)
**BPCE**, **Fineco**, **Sparkasse Rhein-Maas**

### 🇧🇾 Belarus — BYN Br (2)
**Belarusbank**, **Priorbank**

### 🇰🇪 Kenya — KES Ksh (2)
**Equity Bank**, **M-PESA**

### 🇶🇦 Qatar — QAR ر.ق (2)
**Doha Bank**, **QNB Qatar**

### 🇬🇧 United Kingdom — GBP £ (2)
**Chase UK**, **Trading 212**

### 🇨🇴 Colombia — COP $ (1)
**Bancolombia**

### 🇨🇿 Czech Republic — CZK Kč (1)
**mBank CZ**

### 🇴🇲 Oman — OMR ر.ع. (1)
**Bank Muscat**

### 🇵🇰 Pakistan — PKR ₨ (1)
**Faysal Bank**

### 🇷🇺 Russia — RUB ₽ (1)
**T-Bank**

### 🇹🇷 Turkey — TRY ₺ (1)
**Enpara**
<!-- SUPPORTED_BANKS:END -->

</details>

To request a new SMS bank parser or report an SMS parsing issue, open a [bank support request on PennyWise](https://github.com/sarim2000/pennywiseai-tracker/issues/new?template=bank_support_request.md). For email parser issues, open an [issue on Autocent](https://github.com/paresh996/autocent/issues).

## Quick start

```bash
git clone https://github.com/paresh996/autocent.git
cd autocent

# Check environment and run the fast test gate
./init.sh

# Build the free non-Google debug APK
./gradlew :app:assembleFdroidDebug
```

Requirements: Android 8.0+ (API 26), Android Studio Ladybug or newer, and JDK 21.

### Migrating from PennyWise

Export a `.pennywisebackup` file from PennyWise, install Autocent, and import it from Settings > Data & Backup > Import Data. Both plain and `PWENC` encrypted backups work (including `refund_links`). Future exports use `.autocent`. Deep links accept both `autocent://` and `pennywise://`.

## Documentation

- [docs/FORK_FEATURES.md](docs/FORK_FEATURES.md): full list of fork additions
- [docs/FINANCIAL_BRAIN_GUIDE.md](docs/FINANCIAL_BRAIN_GUIDE.md): Financial Brain formulas and models
- [docs/AUTOMATION_GUIDE.md](docs/AUTOMATION_GUIDE.md): MacroDroid, Tasker, and ADB automation reference
- [docs/backup-format.md](docs/backup-format.md): backup schema details
- [docs/UPSTREAM_SYNC_GUIDE.md](docs/UPSTREAM_SYNC_GUIDE.md): pulling updates from upstream
- [PRIVACY.md](PRIVACY.md) / [SECURITY.md](SECURITY.md) / [TRADEMARKS.md](TRADEMARKS.md)
- Website & guide: [autocent.paresh.is-cool.dev](https://autocent.paresh.is-cool.dev)

## Credits and upstream contributors

Autocent builds on [PennyWise](https://pennywise.zynth.dev) (`sarim2000/pennywiseai-tracker`). Thanks to [sarim2000](https://github.com/sarim2000) and everyone below who built the parsers, core architecture, and base app:

<!-- ALL-CONTRIBUTORS-LIST:START - Do not remove or modify this section -->
<!-- prettier-ignore-start -->
<!-- markdownlint-disable -->
<table>
  <tbody>
    <tr>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/Lucifer1590"><img src="https://avatars.githubusercontent.com/Lucifer1590?v=4&s=100" width="100px;" alt="Lucifer1590"/><br /><sub><b>Lucifer1590</b></sub></a><br /><a href="#community-Lucifer1590" title="Community Management">👥</a> <a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3ALucifer1590" title="Bug reports">🐛</a> <a href="#userTesting-Lucifer1590" title="User Testing">📓</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/akshaynexus"><img src="https://avatars.githubusercontent.com/akshaynexus?v=4&s=100" width="100px;" alt="akshaynexus"/><br /><sub><b>akshaynexus</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=akshaynexus" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/WINDY-WINDWARD"><img src="https://avatars.githubusercontent.com/WINDY-WINDWARD?v=4&s=100" width="100px;" alt="WINDY-WINDWARD"/><br /><sub><b>WINDY-WINDWARD</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=WINDY-WINDWARD" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/brukberhane"><img src="https://avatars.githubusercontent.com/brukberhane?v=4&s=100" width="100px;" alt="brukberhane"/><br /><sub><b>brukberhane</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=brukberhane" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/KaushalJyanni"><img src="https://avatars.githubusercontent.com/KaushalJyanni?v=4&s=100" width="100px;" alt="KaushalJyanni"/><br /><sub><b>KaushalJyanni</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=KaushalJyanni" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/cmazwar"><img src="https://avatars.githubusercontent.com/cmazwar?v=4&s=100" width="100px;" alt="cmazwar"/><br /><sub><b>cmazwar</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=cmazwar" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/AyonPal"><img src="https://avatars.githubusercontent.com/AyonPal?v=4&s=100" width="100px;" alt="AyonPal"/><br /><sub><b>AyonPal</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=AyonPal" title="Code">💻</a></td>
    </tr>
    <tr>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/rafi-ghanbari"><img src="https://avatars.githubusercontent.com/rafi-ghanbari?v=4&s=100" width="100px;" alt="rafi-ghanbari"/><br /><sub><b>rafi-ghanbari</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=rafi-ghanbari" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/Chevindu"><img src="https://avatars.githubusercontent.com/Chevindu?v=4&s=100" width="100px;" alt="Chevindu"/><br /><sub><b>Chevindu</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=Chevindu" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/arunpdl"><img src="https://avatars.githubusercontent.com/arunpdl?v=4&s=100" width="100px;" alt="arunpdl"/><br /><sub><b>arunpdl</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=arunpdl" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/hegdenischay"><img src="https://avatars.githubusercontent.com/hegdenischay?v=4&s=100" width="100px;" alt="hegdenischay"/><br /><sub><b>hegdenischay</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=hegdenischay" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/shreyes-shalgar"><img src="https://avatars.githubusercontent.com/shreyes-shalgar?v=4&s=100" width="100px;" alt="shreyes-shalgar"/><br /><sub><b>shreyes-shalgar</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3Ashreyes-shalgar" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/test2a"><img src="https://avatars.githubusercontent.com/test2a?v=4&s=100" width="100px;" alt="test2a"/><br /><sub><b>test2a</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3Atest2a" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/AlphaXyph"><img src="https://avatars.githubusercontent.com/AlphaXyph?v=4&s=100" width="100px;" alt="AlphaXyph"/><br /><sub><b>AlphaXyph</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3AAlphaXyph" title="Bug reports">🐛</a></td>
    </tr>
    <tr>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/kamranbahrami261-beep"><img src="https://avatars.githubusercontent.com/kamranbahrami261-beep?v=4&s=100" width="100px;" alt="kamranbahrami261-beep"/><br /><sub><b>kamranbahrami261-beep</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3Akamranbahrami261-beep" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/jerryn70"><img src="https://avatars.githubusercontent.com/jerryn70?v=4&s=100" width="100px;" alt="jerryn70"/><br /><sub><b>jerryn70</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3Ajerryn70" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/albert-godinho"><img src="https://avatars.githubusercontent.com/albert-godinho?v=4&s=100" width="100px;" alt="albert-godinho"/><br /><sub><b>albert-godinho</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3Aalbert-godinho" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/Mikcharls311"><img src="https://avatars.githubusercontent.com/Mikcharls311?v=4&s=100" width="100px;" alt="Mikcharls311"/><br /><sub><b>Mikcharls311</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3AMikcharls311" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/rhsjudb"><img src="https://avatars.githubusercontent.com/rhsjudb?v=4&s=100" width="100px;" alt="rhsjudb"/><br /><sub><b>rhsjudb</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3Arhsjudb" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/xRahul"><img src="https://avatars.githubusercontent.com/xRahul?v=4&s=100" width="100px;" alt="xRahul"/><br /><sub><b>xRahul</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=xRahul" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/haithamassoli44"><img src="https://avatars.githubusercontent.com/haithamassoli44?v=4&s=100" width="100px;" alt="haithamassoli44"/><br /><sub><b>haithamassoli44</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=haithamassoli44" title="Code">💻</a> <a href="#translation-haithamassoli44" title="Translation">🌍</a></td>
    </tr>
    <tr>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/khushalmajoka"><img src="https://avatars.githubusercontent.com/khushalmajoka?v=4&s=100" width="100px;" alt="khushalmajoka"/><br /><sub><b>khushalmajoka</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=khushalmajoka" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/paul-tharun"><img src="https://avatars.githubusercontent.com/paul-tharun?v=4&s=100" width="100px;" alt="paul-tharun"/><br /><sub><b>paul-tharun</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=paul-tharun" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/chikaezeani"><img src="https://avatars.githubusercontent.com/chikaezeani?v=4&s=100" width="100px;" alt="chikaezeani"/><br /><sub><b>chikaezeani</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=chikaezeani" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/8valet"><img src="https://avatars.githubusercontent.com/8valet?v=4&s=100" width="100px;" alt="8valet"/><br /><sub><b>8valet</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=8valet" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/tashifkhan"><img src="https://avatars.githubusercontent.com/tashifkhan?v=4&s=100" width="100px;" alt="tashifkhan"/><br /><sub><b>tashifkhan</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=tashifkhan" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/gingerjoos"><img src="https://avatars.githubusercontent.com/gingerjoos?v=4&s=100" width="100px;" alt="gingerjoos"/><br /><sub><b>gingerjoos</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=gingerjoos" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/dhruvitdiyora"><img src="https://avatars.githubusercontent.com/dhruvitdiyora?v=4&s=100" width="100px;" alt="dhruvitdiyora"/><br /><sub><b>dhruvitdiyora</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=dhruvitdiyora" title="Code">💻</a></td>
    </tr>
    <tr>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/Vijayabaskar56"><img src="https://avatars.githubusercontent.com/Vijayabaskar56?v=4&s=100" width="100px;" alt="Vijayabaskar56"/><br /><sub><b>Vijayabaskar56</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=Vijayabaskar56" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/Reputable2772"><img src="https://avatars.githubusercontent.com/Reputable2772?v=4&s=100" width="100px;" alt="Reputable2772"/><br /><sub><b>Reputable2772</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=Reputable2772" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/IndrajeetGhatge"><img src="https://avatars.githubusercontent.com/IndrajeetGhatge?v=4&s=100" width="100px;" alt="IndrajeetGhatge"/><br /><sub><b>IndrajeetGhatge</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=IndrajeetGhatge" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/FaintFlower"><img src="https://avatars.githubusercontent.com/FaintFlower?v=4&s=100" width="100px;" alt="FaintFlower"/><br /><sub><b>FaintFlower</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/commits?author=FaintFlower" title="Code">💻</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/Ash-jib-home"><img src="https://avatars.githubusercontent.com/Ash-jib-home?v=4&s=100" width="100px;" alt="Ash-jib-home"/><br /><sub><b>Ash-jib-home</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3AAsh-jib-home" title="Bug reports">🐛</a></td>
      <td align="center" valign="top" width="14.28%"><a href="https://github.com/EzraTD12"><img src="https://avatars.githubusercontent.com/EzraTD12?v=4&s=100" width="100px;" alt="EzraTD12"/><br /><sub><b>EzraTD12</b></sub></a><br /><a href="https://github.com/sarim2000/pennywiseai-tracker/issues?q=author%3AEzraTD12" title="Bug reports">🐛</a></td>
    </tr>
  </tbody>
</table>

<!-- markdownlint-restore -->
<!-- prettier-ignore-end -->

<!-- ALL-CONTRIBUTORS-LIST:END -->

## License

GNU Affero General Public License v3.0. See [LICENSE](LICENSE).

---

<p align="center">
<a href="https://autocent.paresh.is-cool.dev">Website</a> •
<a href="https://github.com/paresh996/autocent/releases">Download</a> •
<a href="https://pennywise.zynth.dev">Upstream PennyWise</a> •
<a href="https://github.com/paresh996/autocent/issues">Report Bug</a>
</p>
