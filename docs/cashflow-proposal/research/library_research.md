# Statement Library: Verification Methodology, Verified Sample, and Risks

Prepared 2026-12-15 for the personal-finance app (Arabic default, English supported). The library has four categories: (1) money and investing, (2) financial management and discipline, (3) charity, giving and generosity, (4) contentment (qanāʿa), trust in God (tawakkul) and provision (rizq). All religious material is drawn from Twelver Shia sources.

---

## 0. How this research was done, and its limits

- **Opening web pages was blocked.** The session's network policy refused direct page fetching (quran.com and api.alquran.cloud were refused), and the owner declined a request to allow the Qur'an and hadith hosts. So I could not open any web page in this task.
- **What I used instead.**
  1. **Web search with exact Arabic or English phrases in quotation marks.** A URL counts as "located" only when the search engine returned that URL for the exact phrase, and the result text confirmed the wording, numbering or citation. I did not read these pages in full. This is verification level **L1 (search-located)**, defined in A.6. Every narration in the sample is L1 and needs Check 1 and Check 2 (A.7) before publication.
  2. **Qur'an text checked offline.** I downloaded two independent Qur'an datasets through the package registry, which the network policy allows:
     - (a) the Tanzil Uthmani Arabic text plus Tanzil's `en.shakir` English, bundled in the npm package `quran@0.0.9`. Its install script pulls `quran-uthmani` and `en.shakir` from tanzil.net.
     - (b) an Uthmani text taken from QuranEnc (King Fahd Complex lineage), bundled in npm `quran-cloud@1.0.0`.

     For every verse in the sample, the letter skeletons of the two texts match once diacritics are stripped. The only difference is the rubʿ al-ḥizb marker ۞, which appears in (b) only, at 2:263 and 11:6.

     I confirmed Shakir's wording for 65:3 word for word through search: corpus.quran.com lists the same text. For the other Shakir verses I relied on the Tanzil dataset alone.
- **Access date** for every URL below: **2026-12-15**.

---

## A. Verification methodology for the full 1,000-item library

### A.1 Acceptable sources (in priority order) and how to cite each

| Tier | Work | Use | Edition / citation rule |
|---|---|---|---|
| 1 | **Qur'an** (Ḥafṣ ʿan ʿĀṣim) | Direct quotation | Arabic: Tanzil Uthmani or Simple text, used verbatim. It is reported to be under CC BY 3.0, with attribution and a link to tanzil.net required and changes not allowed. Confirm this on tanzil.net, which I could not open. Alternative: the King Fahd Complex (KFGQPC) Ḥafṣ text, after checking its licence. Cite as `Q 65:3` and store `surah`, `ayah_start`, `ayah_end`, and `is_excerpt`. |
| 1 | Qur'an English | Translation | Preferred: **ʿAlī Qulī Qarāʾī**, *The Qur'an with a Phrase-by-Phrase English Translation* (ICAS Press, London, with the Centre for Translation of the Holy Qur'an, Qom). Editions: 2003, 2005 (2nd revised), 2009 (3rd revised). **Fix one edition**, because wording changes between them. Example, Q 65:3: an npm copy reads "from whence he does not count upon", but the Qarai text on quran.is reads "whence he does not reckon". A commercial licence is required. Fallback: M. H. Shakir (Tahrike Tarsile Qur'an), which has a provenance dispute (see C.2). |
| 1 | **Nahj al-Balāgha** (al-Sharīf al-Raḍī, d. 406/1015) | Direct quotation | Base numbering: **Ṣubḥī al-Ṣāliḥ** (SS) edition. Cite as `Nahj al-Balagha, Saying 67 [SS]`, `Sermon n [SS]` or `Letter 31 [SS]`. Store other numberings (Muḥammad ʿAbduh, Ibn Abī al-Ḥadīd, Fayḍ al-Islām) in `alt_numbering`. Use the concordance in *al-Muʿjam al-mufahras li-alfāẓ Nahj al-Balāgha* (Muḥammadī & Dashtī). WikiShia's sermon table is built from it and shows offsets between editions; for example, a sermon numbered 66 in SS is 65 in Fayḍ al-Islām and Ibn Abī al-Ḥadīd and 62 in ʿAbduh. Note that Nahj al-Balāgha has **no chains**. Its source studies trace sayings to earlier works. |
| 1 | **al-Kāfī** (al-Kulaynī) | Direct quotation | Cite **volume / kitāb / bāb / page / ḥadīth number in the chapter**, and name the printed edition. The usual reference is the Ghaffārī edition, Dār al-Kutub al-Islāmiyya, Tehran, 8 vols; record the printing used. The Dār al-Ḥadīth edition (15 vols) has different volume and page numbers, so record which edition you used. Short form: `al-Kafi 2:65:3 (Ghaffari)`. Also store the thaqalayn.net locator (`/hadith/2/1/32/3` = vol. 2, book 1, chapter 32, ḥadīth 3, as seen in search results). |
| 2 | Man lā yaḥḍuruhu al-faqīh, al-Khiṣāl, ʿUyūn akhbār al-Riḍā, Amālī (al-Ṣadūq) | Direct quotation | Edition plus vol:page:ḥadīth number. The Faqīh numbers its ḥadīths serially, so store that number as well. |
| 2 | Tuḥaf al-ʿUqūl (Ibn Shuʿba) | Direct quotation | Edition plus page. The author dropped the chains, so record `sanad.status = "no_isnad_in_source"`. |
| 2 | Ghurar al-Ḥikam (al-Āmidī) | Direct quotation | Edition plus entry number, since numbering differs between editions. There are no chains. Display as "attributed to Imam ʿAlī (ʿa) in *Ghurar al-Ḥikam*". |
| 3 | Biḥār al-Anwār (al-Majlisī) | Compiler | Cite vol:page:ḥadīth number, but **trace the narration to the earlier source Biḥār cites** and verify it there where possible. |
| 3 | Mīzān al-Ḥikma (Rayshahrī); English: *The Scale of Wisdom* | Finding aid only | **Never the sole citation.** Use its references (e.g. "al-Kāfī 2/65/3") to reach the primary text, verify there, and store the Mīzān entry number in `alt_locators`. |
| — | Digital editions accepted for checking | | thaqalayn.net (al-Kāfī with Sarwar's English and gradings; Nahj al-Balāgha is book 32 there), balagha.app, al-islam.org, lib.eshia.ir, shiaonlinelibrary.com, hadith.net (Mīzān). Before publication, at least one check must be made against a scan of the named print edition or the printed book itself. |
| ✗ | Not acceptable as sources | | Quote sites (Goodreads, BrainyQuote, quotewise), social media, forum posts, and anything generated by an LLM. Forums can be **leads**. For example, the alkafeel.net Q&A threads are useful *because* they debunk spurious sayings. |

### A.2 Nahj al-Balāgha numbering: what I observed in this task

- "Be generous but not a squanderer…" is **33** on thaqalayn.net and balagha.app but **36** on an alkafeel.net forum list.
- "He who is moderate does not become destitute" is **140** on balagha.app, but a Persian wiki (wikifeqh) uses 140 for a *different* saying.
- "Contentment is wealth that does not run out" is **57** on balagha.app and appears again as **475** there. Al-Raḍī notes that it is also narrated from the Prophet (ṣ). islamplus.net uses yet another number.
- "Provision is of two kinds: provision you seek and provision that seeks you" is cited as **369** on wikifeqh. One forum says the wording comes from the testament to Muḥammad ibn al-Ḥanafiyya. **I left it out of the sample** because the numbering and placement are unresolved.

**Rule:** always store `numbering_system`. Never show a bare number. Fill `alt_numbering` during review.

### A.3 Citation display formats (Arabic / English)

- Qur'an: `﴿…﴾ [الطلاق: 3]` / `Qur'an 65:3 (tr. Qarai, 2nd rev. ed.)`
- Nahj: `نهج البلاغة، الحكمة 67 (ترقيم صبحي الصالح)` / `Nahj al-Balagha, Saying 67 (Subhi al-Salih numbering)`
- al-Kāfī: `الكافي، ج2، كتاب الإيمان والكفر، باب …، ص65، ح3` / `al-Kafi, vol. 2, Book of Faith and Disbelief, Ch. "…", p. 65, no. 3`

### A.4 Recording chain strength (sanad) without over-claiming

- Store a grading **only with a named grader and work**. Examples: al-Majlisī, *Mirʾāt al-ʿUqūl*; al-Behbūdī, *Ṣaḥīḥ al-Kāfī*; Āṣif Muḥsinī, *Muʿjam al-aḥādīth al-muʿtabara*. Copy the grader's own term (ṣaḥīḥ / ḥasan / muwaththaq / ḍaʿīf / majhūl / mursal), with volume and page.
- Allowed `sanad.status` values: `graded`, `not_recorded`, `no_isnad_in_source` (Nahj, Ghurar, Tuḥaf), `disputed`.
- **Never** turn a grading into "authentic" or "ṣaḥīḥ" in the user interface. Show it as "Graded *ḥasan* by al-Majlisī (Mirʾāt al-ʿUqūl)". Scholars do not all follow one grader; al-islam.org has a Q&A on whether al-Majlisī's gradings of al-Kāfī are agreed upon (https://al-islam.org/node/103203). A weak chain does **not** mean fabricated, and appearing in al-Kāfī does **not** mean every chain is sound. The scholar reviewer decides whether an item is included.
- For ethical sayings with no chain (Nahj, Ghurar), state that plainly in the detail view: "Compiled without chains by al-Sharīf al-Raḍī".
- Do not import Sunni gradings for Shia sources, or the other way round. If a saying turns up only in Sunni collections, it is out of scope. For example, "Whoever is content with little provision from God…" came up only in al-Bayhaqī's *Shuʿab* (reported weak). I could not locate it in al-Kāfī, so it is excluded.

### A.5 Labels (`label` field) and display rules

| Label | Meaning | Display rule |
|---|---|---|
| `QURAN` | Exact verse text, or a marked excerpt | Ornate brackets ﴿ ﴾; full reference; English translator and edition named. Use "…" for excerpts, and store the full verse. |
| `NARRATION_QUOTE` | Exact wording of a narration from a named source and edition | Quotation marks; speaker with honorific; full citation. |
| `NARRATION_PARAPHRASE` | Summary of one *specific, located* narration | **No quotation marks and no "Imam X said".** Use: "Based on a narration from Imam al-Ṣādiq (ʿa) in al-Kāfī 2:65:3: …" |
| `EDITORIAL_INSPIRED` | The app's own words, inspired by a cited teaching | Shown as the app's voice, with an "Inspired by: Q 2:282" link. Never attributed. |
| `EDITORIAL` | Original statement written by the app team (secular) | No attribution. Optionally "— [App name]". |
| `ATTRIBUTED_QUOTE` | Verified quotation from a named (non-religious) person | Quotation marks; name, work, year. |
| `GENERAL_WISDOM_UNKNOWN` | Proverb of unknown origin | **Recommendation: exclude.** It is not allowed in categories 3–4 at all. In categories 1–2, rewrite it as `EDITORIAL` instead of keeping an unattributed proverb, because users tend to assume one. If kept, show it as "مثل شائع / common saying" and never attribute it. |

### A.6 Verification levels

- **L0** Candidate: unverified.
- **L1** Search-located: an exact-phrase search returned the URL and matching text, but the page was not read. *This is what this task achieved for narrations and secular quotes.*
- **L2** Read in full on a recognised digital edition, with surrounding text, edition and number recorded.
- **L3** Checked against a scan or print of the named edition, with page recorded.
- **Publishing threshold:**
  - Religious items need **two independent checks at L2 or higher, at least one of them L3**, plus scholar sign-off.
  - Qur'an items need two independent digital texts matching on letters and diacritics, plus a translation check against the licensed edition.
  - Secular attributed quotes need L2 at the primary source (e.g. the berkshirehathaway.com letter, the Gutenberg text).

### A.7 Review workflow

1. **Draft.** The writer creates the item with its label, candidate source and intended category. Nothing is written "from memory": every religious item starts from a primary-text locator.
2. **Check 1 (Researcher A).** Opens the primary edition, copies the Arabic *from the source* (never retypes it), records the full context, edition, numbering, variant readings and any grading. Sets the level to L2 or L3.
3. **Check 2 (Researcher B, independent).** Starts from the citation only, without seeing A's text, and finds the passage again. An automated character-level diff runs on A's and B's copies, once with diacritics stripped and once with diacritics; I used this method for the Qur'an sample. Any difference is resolved against the print edition.
4. **Translation check.** For the Qur'an, the English is compared to the licensed edition. For narrations, the app's English is checked for fidelity, with interpolations in [brackets].
5. **Scholar review (flag `scholar_review.required = true` for all `QURAN`, `NARRATION_*` and `EDITORIAL_INSPIRED` items).** A qualified Twelver scholar (ḥawza-trained) checks:
   - attribution and speaker;
   - context, i.e. no misleading excerpt, and verses addressed to the Prophet (ṣ) shown as such;
   - the sanad note;
   - the theology of the rendering, especially rizq, tawakkul and charity items, to rule out "give in order to get rich" readings;
   - fiqh-sensitive wording (ribā, interest, insurance).
6. **Finance review** for categories 1–2: accuracy, no personalised advice, and no endorsement of specific products. Flag items touching interest, debt instruments, crypto or leverage for scholar review too.
7. **Approve and publish.** Only `status = approved` items ship. Every edit after approval creates a new version and repeats checks 2 and 5.
8. **After launch.** An in-app "Report an issue with this source" button feeds a triage queue, and a sample is re-audited every year.

Suggested mix: about 250 items per category. For categories 3–4, roughly 40% Qur'an, 40% narrations and 20% editorial-inspired. For categories 1–2, mostly editorial, a few verified attributed quotes, and optional cross-tagged religious items (see B.5).

### A.8 Data schema per entry

| Field | Type | Notes |
|---|---|---|
| `id` | string | e.g. `C4-010` |
| `category` | enum | `money_investing`, `financial_discipline`, `charity_giving`, `contentment_tawakkul_rizq` |
| `secondary_categories` | enum[] | for cross-tagging |
| `tags` | string[] | e.g. `["tawakkul","effort"]` |
| `label` | enum | see A.5 |
| `text_ar` | string | exactly as displayed |
| `text_en` | string | exactly as displayed |
| `text_en_source` | object | `{type: licensed_translation, translator, edition, year}` or `{type: app_translation, translator, reviewed_by}` |
| `is_excerpt` / `excerpt_note` | bool / string | |
| `full_context_ar` | string | the full verse or narration, for reviewers |
| `attribution` | object | `{speaker_en, speaker_ar, honorific, attribution_note}`, e.g. "also narrated from the Prophet (ṣ)" |
| `quran_ref` | object | `{surah, ayah_start, ayah_end, arabic_text_source: "Tanzil Uthmani vX", translation_edition}` |
| `source` | object | `{work, author, edition, volume, kitab, bab, page, hadith_no, numbering_system, alt_numbering: {...}}` |
| `alt_locators` | object[] | `{system: "thaqalayn"/"Mizan al-Hikma"/..., ref, url}` |
| `variants` | string[] | variant readings with their sources |
| `sanad` | object | `{status, gradings: [{grader, work, vol, page, term_ar}], display_text}` |
| `verification` | object | `{level: L0–L3, checks: [{checker, date, method, edition_used, urls[], page, result, notes}]}` (at least 2) |
| `scholar_review` | object | `{required, status, reviewer, date, notes}` |
| `finance_review` | object | `{required, status, reviewer, date}` |
| `licence` | object | `{ar_text, en_text, attribution_required, notes}` |
| `display` | object | `{quote_marks, show_source_inline, allow_in_notifications}` |
| `status` | enum | `draft`, `checked_1`, `checked_2`, `scholar_review`, `approved`, `rejected`, `retired` |
| `rejection_reason` | string | e.g. "no early source" |
| `created_at`, `updated_at`, `version` | | |

Example (sample item C4-10, in its current state):

```json
{
  "id": "C4-10",
  "category": "contentment_tawakkul_rizq",
  "label": "NARRATION_QUOTE",
  "text_ar": "الغنى والعز يجولان، فإذا ظفرا بموضع التوكل أوطنا",
  "text_en": "Wealth and honour roam about; when they come upon a place of trust [in God], they settle there.",
  "text_en_source": {"type": "app_translation", "translator": "draft", "reviewed_by": null},
  "is_excerpt": true,
  "excerpt_note": "Isnad and opening words to be copied from the edition at Check 1",
  "attribution": {"speaker_en": "Imam Jaʿfar al-Ṣādiq", "speaker_ar": "الإمام جعفر الصادق", "honorific": "ʿa"},
  "source": {"work": "al-Kafi", "author": "al-Kulayni", "edition": "Ghaffari (Dar al-Kutub al-Islamiyya) – confirm printing",
             "volume": 2, "kitab": "Kitab al-Iman wa al-Kufr", "bab": "PENDING (tawakkul chapter)", "page": 65, "hadith_no": 3},
  "alt_locators": [{"system": "thaqalayn", "ref": "2/1/32/3", "url": "https://thaqalayn.net/hadith/2/1/32/3"},
                   {"system": "Mizan al-Hikma", "ref": "6709", "url": "https://hadith.net/en/n3680-e34300-p3.html"}],
  "sanad": {"status": "not_recorded", "gradings": [], "display_text": null},
  "verification": {"level": "L1", "checks": [{"checker": "research-agent", "date": "2026-12-15", "method": "exact-phrase web search",
                   "urls": ["https://hadith.net/en/n3680-e34300-p3.html", "https://thaqalayn.net/hadith/2/1/32/3"], "result": "located"}]},
  "scholar_review": {"required": true, "status": "pending"},
  "status": "draft"
}
```

---

## B. Sample entries (40: 10 per category)

How to read this section:

- "Located at" lists the URLs the search engine returned for the exact phrase, and what those results confirmed. **These pages were not opened** (level L1).
- All Qur'an Arabic is the Tanzil Uthmani text, cross-checked offline against the QuranEnc/KFGQPC text (B.0).
- All Qur'an English is **M. H. Shakir**, from the Tanzil `en.shakir` dataset. It is used here only because I could verify it offline. For production, license Qarai (see C.2).
- Access date for everything: **2026-12-15**.

### B.0 Qur'an verification record (applies to every `QURAN` row)

- Arabic: Tanzil Uthmani text, from npm `quran@0.0.9` (its install script downloads `quran-uthmani` from tanzil.net). Second text: QuranEnc Uthmani, from npm `quran-cloud@1.0.0`. After normalisation, the letter skeletons match for 2:261, 2:263, 2:274, 3:92, 34:39, 76:8–9, 64:16, 65:2–3, 11:6, 51:22, 14:7, 57:23, 94:5–6 and 3:159. The only differences are the ۞ markers at 2:263 and 11:6. The Tanzil copy has no pause (waqf) marks; production should use a text with them.
- English: Tanzil `en.shakir`. 65:3 was confirmed word for word via search: https://corpus.quran.com/translation.jsp?chapter=65&verse=3
- Reference URLs (canonical links, not opened): `https://tanzil.net/#S:A`, `https://corpus.quran.com/translation.jsp?chapter=S&verse=A`

---

### Category 1: Money and investing (3 attributed quotations at L1, 7 editorial)

**C1-01** · `ATTRIBUTED_QUOTE`
- EN: "In fact, when we own portions of outstanding businesses with outstanding managements, our favorite holding period is forever."
- AR (app translation): «في الواقع، حين نملك حصصاً في شركات متميزة تديرها إدارات متميزة، فإن مدة الاحتفاظ المفضّلة لدينا هي: إلى الأبد.»
- Source: Warren Buffett, Berkshire Hathaway Chairman's Letter for **1988**. Fortune misdates it to 1989.
- Located at: https://berkshirehathaway.com/letters/1988.html (returned by search; full sentence as given by novelinvestor.com, https://novelinvestor.com/happy-hour-qualifying-forever/).
- Note: Buffett qualified this in the 2016 letter ("we have made no commitment…"). Do not shorten it to "my favorite holding period is forever".

**C1-02** · `ATTRIBUTED_QUOTE`
- EN: "Long ago, Ben Graham taught me that 'Price is what you pay; value is what you get.'"
- AR (app translation): «منذ زمن بعيد علّمني بن غراهام أن "السعر هو ما تدفعه، والقيمة هي ما تحصل عليه".»
- Source: Warren Buffett, Berkshire Hathaway **2008** shareholder letter (dated 27 Feb 2009, p. 5, per a secondary citation).
- Located at: https://davidjwaldron.substack.com/p/an-enduring-investment-truth and https://monevator.com/warren-buffetts-annual-letter-to-shareholders-2008/print/
- Check 1 must use the primary: berkshirehathaway.com/letters/2008ltr.pdf.
- Note: Buffett credits Graham, so attribute it as "Buffett, crediting Benjamin Graham", not "Buffett said".

**C1-03** · `ATTRIBUTED_QUOTE`
- EN: "The investor's chief problem—and even his worst enemy—is likely to be himself."
- AR (app translation): «مشكلة المستثمر الأولى ـ بل وألدّ أعدائه ـ هي على الأرجح نفسُه.»
- Source: Benjamin Graham, *The Intelligent Investor*. Several sources say chapter 8 ("The Investor and Market Fluctuations"), but this was **not confirmed**; the edition and page are pending.
- Located at: https://jasonzweig.com/youre-not-paranoid-the-market-is-out-to-get-you/ and https://www.evidenceinvestor.com/post/your-chief-problem-and-worst-enemy-as-an-investor

**C1-04** · `EDITORIAL`
- AR: «ابنِ صندوقاً للطوارئ قبل أن تستثمر، كي لا تُضطرّ إلى البيع في توقيت سيئ.»
- EN: "Build an emergency fund before you invest, so you are never forced to sell at a bad time."

**C1-05** · `EDITORIAL`
- AR: «توزيعُ مدخراتك على أصول مختلفة يحدّ من أثر خسارة أيٍّ منها.»
- EN: "Spreading your savings across different assets limits the damage of any single loss."

**C1-06** · `EDITORIAL`
- AR: «الرسوم الصغيرة تتراكم عبر السنين؛ اعرف كم تدفع قبل أن تستثمر.»
- EN: "Small fees add up over the years; know what you are paying before you invest."

**C1-07** · `EDITORIAL`
- AR: «العائد الأعلى يأتي عادةً مع مخاطرة أعلى، وأيّ وعدٍ بربحٍ كبيرٍ ومضمون يستحق الحذر.»
- EN: "Higher returns usually come with higher risk; any promise of large, guaranteed profit deserves suspicion."

**C1-08** · `EDITORIAL`
- AR: «المال الذي ستحتاجه قريباً لا يناسبه استثمارٌ متقلّب.»
- EN: "Money you will need soon does not belong in a volatile investment."

**C1-09** · `EDITORIAL`
- AR: «لا تستثمر في شيء لا تستطيع أن تشرح كيف يحقق أرباحه.»
- EN: "Don't invest in something if you can't explain how it makes money."

**C1-10** · `EDITORIAL`
- AR: «البدء مبكراً بمبلغ صغير قد يتفوّق على البدء متأخراً بمبلغ أكبر، لأن الأرباح المُعاد استثمارها تنمو بدورها.»
- EN: "Starting early with a small amount can beat starting late with more, because reinvested gains grow too."
- Note: this says "returns" or "gains", not "interest" (see C.4).

### Category 2: Financial management and discipline (2 attributed quotations at L1, 8 editorial including 1 editorial-inspired)

**C2-01** · `ATTRIBUTED_QUOTE`
- EN: "Beware of little expenses; a small leak will sink a great ship."
- AR (app translation): «احذر النفقات الصغيرة؛ فتسرّبٌ صغير يُغرق سفينة عظيمة.»
- Source: Benjamin Franklin, "The Way to Wealth": the preface to *Poor Richard Improved* (1758), spoken by "Father Abraham" quoting Poor Richard.
- Located at: https://teachingamericanhistory.org/document/the-way-to-wealth/ and the documentary edition entry https://founders.archives.gov/documents/Franklin/01-07-02-0146
- Note: modern spelling. The 1758 text and some quotations differ slightly ("expense"/"Expences"). Fix the wording against the Founders Online text at Check 1.

**C2-02** · `ATTRIBUTED_QUOTE` (fictional speaker)
- EN: "Annual income twenty pounds, annual expenditure nineteen nineteen and six, result happiness."
- AR (app translation): «الدخل السنوي عشرون جنيهاً، والإنفاق السنوي تسعة عشر جنيهاً وتسعة عشر شلناً وستة بنسات: النتيجة سعادة.»
- Source: Mr Micawber, in Charles Dickens, *David Copperfield*, ch. 12.
- Located at: https://www.gutenberg.org/files/766/766-h/766-h.htm (Project Gutenberg #766) and https://Www.wikipedia.org/wiki/Micawber
- Note: the second half ("…twenty pounds ought and six, result misery") has an "ought/nought" variant across sources. It is left out until checked at Gutenberg. Attribute it to the character and the author, not "Dickens said".

**C2-03** · `EDITORIAL`
- AR: «ادّخر أولاً، ثم أنفق ما تبقّى.»
- EN: "Save first, then spend what is left."

**C2-04** · `EDITORIAL`
- AR: «سجّل مصروفاتك لمدة شهر واحد، وسترى إلى أين يذهب مالك فعلاً.»
- EN: "Track your spending for one month, and you will see where your money actually goes."

**C2-05** · `EDITORIAL`
- AR: «الميزانية ليست قيداً، بل خطةٌ تحدّد وجهة مالك قبل أن تُنفقه.»
- EN: "A budget is not a cage; it is a plan for your money before you spend it."

**C2-06** · `EDITORIAL` (finance and scholar flag: debt cost)
- AR: «ابدأ بسداد الدَّين الأعلى كلفةً، فهو الأسرع استنزافاً لدخلك.»
- EN: "Pay off your most expensive debt first; it drains your income fastest."

**C2-07** · `EDITORIAL`
- AR: «قبل أي شراء غير ضروري، انتظر يوماً واحداً؛ فكثير من الرغبات تهدأ.»
- EN: "Before any non-essential purchase, wait one day; many urges pass."

**C2-08** · `EDITORIAL`
- AR: «اجعل الادخار تلقائياً يوم استلام دخلك؛ فالانضباط أسهل حين لا يتطلب قراراً كل شهر.»
- EN: "Make saving automatic on payday; discipline is easier when it doesn't need a decision every month."

**C2-09** · `EDITORIAL`
- AR: «حين يرتفع دخلك، لا تدع نفقاتك ترتفع بالقدر نفسه.»
- EN: "When your income rises, don't let your spending rise by the same amount."

**C2-10** · `EDITORIAL_INSPIRED`
- AR: «دوِّن كلَّ دَينٍ تُعطيه أو تأخذه، صغيراً كان أو كبيراً، مع موعد سداده.»
- EN: "Write down every loan you give or take, small or large, with its due date."
- Inspired by: Q 2:282, «… وَلَا تَسْـَٔمُوٓا۟ أَن تَكْتُبُوهُ صَغِيرًا أَوْ كَبِيرًا إِلَىٰٓ أَجَلِهِۦ …» (Tanzil text, checked offline).
- Display as the app's own words with an "Inspired by Q 2:282" link, not as a quotation.

### Category 3: Charity, giving and generosity (7 Qur'an verses verified offline, 3 Nahj al-Balāgha sayings at L1)

**C3-01** · `QURAN` · Q 2:261
- AR: مَّثَلُ ٱلَّذِينَ يُنفِقُونَ أَمْوَٰلَهُمْ فِى سَبِيلِ ٱللَّهِ كَمَثَلِ حَبَّةٍ أَنۢبَتَتْ سَبْعَ سَنَابِلَ فِى كُلِّ سُنۢبُلَةٍ مِّا۟ئَةُ حَبَّةٍ وَٱللَّهُ يُضَٰعِفُ لِمَن يَشَآءُ وَٱللَّهُ وَٰسِعٌ عَلِيمٌ ﴿261﴾
- EN (Shakir): "The parable of those who spend their property in the way of Allah is as the parable of a grain growing seven ears (with) a hundred grains in every ear; and Allah multiplies for whom He pleases; and Allah is Ample-giving, Knowing"
- Verified: B.0. Ref: https://corpus.quran.com/translation.jsp?chapter=2&verse=261

**C3-02** · `QURAN` · Q 2:263
- AR: قَوْلٌ مَّعْرُوفٌ وَمَغْفِرَةٌ خَيْرٌ مِّن صَدَقَةٍ يَتْبَعُهَآ أَذًى وَٱللَّهُ غَنِىٌّ حَلِيمٌ ﴿263﴾
- EN (Shakir): "Kind speech and forgiveness is better than charity followed by injury; and Allah is Self-sufficient, Forbearing."
- Verified: B.0.

**C3-03** · `QURAN` · Q 2:274
- AR: ٱلَّذِينَ يُنفِقُونَ أَمْوَٰلَهُم بِٱلَّيْلِ وَٱلنَّهَارِ سِرًّا وَعَلَانِيَةً فَلَهُمْ أَجْرُهُمْ عِندَ رَبِّهِمْ وَلَا خَوْفٌ عَلَيْهِمْ وَلَا هُمْ يَحْزَنُونَ ﴿274﴾
- EN (Shakir): "(As for) those who spend their property by night and by day, secretly and openly, they shall have their reward from their Lord and they shall have no fear, nor shall they grieve."
- Verified: B.0.
- Note: do not add claims about the occasion of revelation unless a sourced tafsīr note is attached.

**C3-04** · `QURAN` · Q 3:92
- AR: لَن تَنَالُوا۟ ٱلْبِرَّ حَتَّىٰ تُنفِقُوا۟ مِمَّا تُحِبُّونَ وَمَا تُنفِقُوا۟ مِن شَىْءٍ فَإِنَّ ٱللَّهَ بِهِۦ عَلِيمٌ ﴿92﴾
- EN (Shakir): "By no means shall you attain to righteousness until you spend (benevolently) out of what you love; and whatever thing you spend, Allah surely knows it."
- Verified: B.0.

**C3-05** · `QURAN` · Q 34:39 (excerpt)
- AR: … وَمَآ أَنفَقْتُم مِّن شَىْءٍ فَهُوَ يُخْلِفُهُۥ وَهُوَ خَيْرُ ٱلرَّٰزِقِينَ ﴿39﴾
- EN (Shakir): "… whatever thing you spend, He exceeds it in reward, and He is the best of Sustainers."
- Verified: B.0.
- Notes:
  - Shakir's "exceeds it in reward" is interpretive; *yukhlifuhu* is closer to "He replaces it". The npm copy of Qarai reads "He will repay whatever you may spend".
  - Tone flag: show the full verse in the detail view (it opens with "my Lord expands the provision… and tightens it"), so it does not read as a guaranteed financial return.

**C3-06** · `QURAN` · Q 76:8–9
- AR: وَيُطْعِمُونَ ٱلطَّعَامَ عَلَىٰ حُبِّهِۦ مِسْكِينًا وَيَتِيمًا وَأَسِيرًا ﴿8﴾ إِنَّمَا نُطْعِمُكُمْ لِوَجْهِ ٱللَّهِ لَا نُرِيدُ مِنكُمْ جَزَآءً وَلَا شُكُورًا ﴿9﴾
- EN (Shakir): "And they give food out of love for Him to the poor and the orphan and the captive: We only feed you for Allah's sake; we desire from you neither reward nor thanks:"
- Verified: B.0.
- Note: a sourced Shia tafsīr note on the context of revelation may be added only after scholar review.

**C3-07** · `QURAN` · Q 64:16 (excerpt)
- AR: … وَمَن يُوقَ شُحَّ نَفْسِهِۦ فَأُو۟لَٰٓئِكَ هُمُ ٱلْمُفْلِحُونَ ﴿16﴾
- EN (Shakir): "… whoever is saved from the greediness of his soul, these it is that are the successful."
- Verified: B.0.

**C3-08** · `NARRATION_QUOTE` · Imam ʿAlī (ʿa)
- AR: «لَا تَسْتَحِ مِنْ إِعْطَاءِ الْقَلِيلِ، فَإِنَّ الْحِرْمَانَ أَقَلُّ مِنْهُ»
- EN (app draft): "Do not be shy of giving a little, for refusing is less than that." The published English seen at thaqalayn.net reads: "Do not feel ashamed for giving little because refusal is smaller than that." Translator not confirmed.
- Source: *Nahj al-Balāgha*, Saying 67 (thaqalayn.net / balagha.app numbering, consistent with Ṣubḥī al-Ṣāliḥ).
- Located at: https://thaqalayn.net/chapter/32/3/67 (Arabic with this vocalisation, and the English, returned by search); https://islamplus.net/English/Hadith/OneHadith/1012; https://hadith.net/en/n3661-e33966-p6.html (Mīzān, cites Nahj 67).
- Sanad: `no_isnad_in_source`.
- Level: L1.

**C3-09** · `NARRATION_QUOTE` · Imam ʿAlī (ʿa)
- AR: «مَنْ أَيْقَنَ بِالْخَلَفِ جَادَ بِالْعَطِيَّةِ»
- EN (app draft): "Whoever is certain of the replacement gives generously." The published English seen at balagha.app reads: "He who is sure of a good return is generous in giving."
- Source: *Nahj al-Balāgha*, Saying 138 (balagha.app numbering).
- Located at: https://balagha.app/Sayings/138/export
- Sanad: `no_isnad_in_source`.
- Level: L1.

**C3-10** · `NARRATION_QUOTE` · Imam ʿAlī (ʿa)
- AR: «إن الله سبحانه فرض في أموال الأغنياء أقوات الفقراء، فما جاع فقير إلا بما مُتِّع به غني، والله تعالى سائلهم عن ذلك»
- EN (app draft): "God, Glorified is He, has made the sustenance of the poor an obligation in the wealth of the rich; so no poor person goes hungry except through what a rich person has been allowed to enjoy, and God, Exalted, will ask them about that."
- Source: *Nahj al-Balāgha*, Saying 328.
- Located at: https://balagha.app/Sayings/328; https://hadith.net/en/post/65205/nahj-al-balagha-hadith-n-328/; https://hadith.net/en/n3678-e34162-p7.html (Mīzān no. 1447, "the rich's responsibility for the hunger of the poor").
- Both halves of the Arabic were confirmed by separate exact-phrase searches. Vocalisation is to be copied at Check 1.
- Variant: *Yanābīʿ al-Mawadda* reads «مُنِع» ("withheld") for «مُتِّع», per a search result. Record this in `variants`.
- Level: L1.

### Category 4: Contentment, tawakkul and rizq (7 Qur'an verses verified offline, 2 Nahj al-Balāgha sayings and 1 al-Kāfī narration at L1)

**C4-01** · `QURAN` · Q 65:2–3 (excerpt)
- AR: … وَمَن يَتَّقِ ٱللَّهَ يَجْعَل لَّهُۥ مَخْرَجًا ﴿2﴾ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ وَمَن يَتَوَكَّلْ عَلَى ٱللَّهِ فَهُوَ حَسْبُهُۥٓ … ﴿3﴾
- EN (Shakir): "… whoever is careful of (his duty to) Allah, He will make for him an outlet, And give him sustenance from whence he thinks not; and whoever trusts in Allah, He is sufficient for him …"
- Verified: B.0, plus a search confirmation of the Shakir wording at https://corpus.quran.com/translation.jsp?chapter=65&verse=3
- Context note: 65:2 comes inside rulings on divorce. Widely quoted on its own, but add a context line.

**C4-02** · `QURAN` · Q 11:6 (excerpt)
- AR: وَمَا مِن دَآبَّةٍ فِى ٱلْأَرْضِ إِلَّا عَلَى ٱللَّهِ رِزْقُهَا … ﴿6﴾
- EN (Shakir): "And there is no animal in the earth but on Allah is the sustenance of it …"
- Verified: B.0.

**C4-03** · `QURAN` · Q 51:22
- AR: وَفِى ٱلسَّمَآءِ رِزْقُكُمْ وَمَا تُوعَدُونَ ﴿22﴾
- EN (Shakir): "And in the heaven is your sustenance and what you are threatened with."
- Verified: B.0.
- Tone note: Shakir's "threatened with" is harsh. The npm copy of Qarai reads "what you are promised". This supports using Qarai in production.

**C4-04** · `QURAN` · Q 14:7
- AR: وَإِذْ تَأَذَّنَ رَبُّكُمْ لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ وَلَئِن كَفَرْتُمْ إِنَّ عَذَابِى لَشَدِيدٌ ﴿7﴾
- EN (Shakir): "And when your Lord made it known: If you are grateful, I would certainly give to you more, and if you are ungrateful, My chastisement is truly severe."
- Verified: B.0.
- Note: show the full verse. Do not cut it to the promise only without an ellipsis and scholar approval.

**C4-05** · `QURAN` · Q 57:23
- AR: لِّكَيْلَا تَأْسَوْا۟ عَلَىٰ مَا فَاتَكُمْ وَلَا تَفْرَحُوا۟ بِمَآ ءَاتَىٰكُمْ وَٱللَّهُ لَا يُحِبُّ كُلَّ مُخْتَالٍ فَخُورٍ ﴿23﴾
- EN (Shakir): "So that you may not grieve for what has escaped you, nor be exultant at what He has given you; and Allah does not love any arrogant boaster:"
- Verified: B.0.
- Context: this verse continues 57:22 (events are recorded in a Book).

**C4-06** · `QURAN` · Q 94:5–6
- AR: فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا ﴿5﴾ إِنَّ مَعَ ٱلْعُسْرِ يُسْرًا ﴿6﴾
- EN (Shakir): "Surely with difficulty is ease. With difficulty is surely ease."
- Verified: B.0.
- Note: the npm Qarai file merges 94:5–6 and is misaligned from there on. **Do not use that package as a source.**

**C4-07** · `QURAN` · Q 3:159 (excerpt)
- AR: … فَإِذَا عَزَمْتَ فَتَوَكَّلْ عَلَى ٱللَّهِ إِنَّ ٱللَّهَ يُحِبُّ ٱلْمُتَوَكِّلِينَ ﴿159﴾
- EN (Shakir): "… so when you have decided, then place your trust in Allah; surely Allah loves those who trust."
- Verified: B.0.
- Context: addressed to the Prophet (ṣ), right after "consult them in the affair". This pairs well with planning content: decide, then trust.

**C4-08** · `NARRATION_QUOTE` · Imam ʿAlī (ʿa)
- AR: «كفى بالقناعة ملكاً، وبحسن الخلق نعيماً. وسُئل (عليه السلام) عن قوله تعالى: ﴿فَلَنُحْيِيَنَّهُۥ حَيَوٰةً طَيِّبَةً﴾ فقال: هي القناعة»
- EN (app draft): "Contentment suffices as a kingdom, and good character as a blessing. He was asked about God's words 'We will surely grant him a good life' [Q 16:97] and said: 'It is contentment.'"
- Published English seen: "Contentment is as good as estate, and goodness of moral character is as good as a blessing" (hadith.net). thaqalayn.net: "…was asked about Allāh's saying, 'We will certainly make him live a life good and pure,' and he said it means contentment."
- Source: *Nahj al-Balāgha*, Saying 229.
- Located at: https://thaqalayn.net/chapter/32/3/229; https://hadith.net/en/post/64954/nahj-al-balagha-hadith-n-229/
- The first sentence and the verse phrase were matched as exact phrases. The final words «هي القناعة» were not matched exactly and must be confirmed at Check 1. The verse text is Tanzil Q 16:97.
- Level: L1.

**C4-09** · `NARRATION_QUOTE` · Imam ʿAlī (ʿa), with an attribution note
- AR: «القناعة مال لا ينفد» — al-Raḍī's note: «وقد روي هذا الكلام عن النبي (صلى الله عليه وآله)»
- EN (app draft): "Contentment is wealth that does not run out." The published English seen at balagha.app reads: "Contentment is wealth that does not diminish". The appended note reads: "This saying has also been related from the Prophet…"
- Source: *Nahj al-Balāgha*, Saying 57. It recurs as Saying 475 on balagha.app ("some have narrated it from the Prophet").
- Located at: https://balagha.app/Sayings/57; https://balagha.app/Sayings/475/export; https://hadith.net/en/n3663-e34194-p1.html (Mīzān, under "Contentment", gives the Prophet-attributed version).
- `attribution.attribution_note` must carry al-Raḍī's remark. Never "correct" it to one speaker.
- Level: L1.

**C4-10** · `NARRATION_QUOTE` · Imam Jaʿfar al-Ṣādiq (ʿa)
- AR: «الغنى والعز يجولان، فإذا ظفرا بموضع التوكل أوطنا»
- EN (app draft): "Wealth and honour roam about; when they come upon a place of trust [in God], they settle there."
- Source: *al-Kāfī*, vol. 2, Kitāb al-Īmān wa-l-Kufr, chapter on tawakkul (chapter title **pending**), p. 65, no. 3. Thaqalayn locator 2/1/32/3.
- Located at:
  - https://hadith.net/en/n3680-e34300-p3.html and https://hadith.net/en/post/55214/scale-of-wisdim-f/p1875/ (Mīzān al-Ḥikma no. 6709, cites "al-Kāfī 2/65/3", attributed to Imam al-Ṣādiq).
  - https://thaqalayn.net/hadith/2/1/32/3. The search result showed the closing English, "If they find a place, where trust is found, they settle just therein". Hadith 5 of the same thaqalayn chapter is the narration on the levels of tawakkul in Q 65:3.
- The isnad and the opening words were **not** verified and must be copied from the edition.
- Sanad: `not_recorded`. Record al-Majlisī's grading from *Mirʾāt al-ʿUqūl* at Check 1; I did not see it.
- Level: L1.

### B.4 Sample totals

| Category | Entries | Qur'an (offline 2-text check) | Narrations (L1) | Attributed secular (L1) | Editorial |
|---|---|---|---|---|---|
| 1 Money & investing | 10 | – | – | 3 | 7 |
| 2 Discipline | 10 | – | – | 2 | 8 (incl. 1 inspired) |
| 3 Charity | 10 | 7 | 3 (Nahj) | – | – |
| 4 Contentment / tawakkul / rizq | 10 | 7 | 3 (2 Nahj, 1 al-Kāfī) | – | – |

### B.5 Other located candidates, not in the 40 (useful for cross-tagging religious items into category 2)

- Nahj Saying 33: «كُنْ سَمَحاً وَلَا تَكُنْ مُبَذِّراً، وَكُنْ مُقَدِّراً وَلَا تَكُنْ مُقَتِّراً». Located at https://thaqalayn.net/chapter/32/3/33 and https://balagha.app/Sayings/33/export. Numbered 36 on an alkafeel.net forum list.
- Nahj Saying 140: «مَا عَالَ مَنِ اقْتَصَدَ» ("He who is moderate does not become destitute"). Located at https://balagha.app/Sayings/140/export
- Nahj Saying 258: «إذا أملقتم فتاجروا الله بالصدقة». Located at https://islamplus.net/english/hadith/OneHadith/1101 and al-islam.org (node 44230).
- Nahj Letter 31 (to al-Ḥasan): «فَخَفِّضْ فِي الطَّلَبِ وَأَجْمِلْ فِي الْمُكْتَسَبِ، فَإِنَّهُ رُبَّ طَلَبٍ قَدْ جَرَّ إِلَى حَرَبٍ». Located at https://al-islam.org/ar/node/38191 (the search result showed it vocalised «حَربٍ»). Note for the reviewer: confirm the vocalisation against a commentary. The usual reading is «حَرَب», loss or plunder of property, not «حَرْب», "war". I did not verify this in this task.
- Qur'an, letter skeleton verified offline: 17:26–27, 17:29, 25:67 (moderation in spending) and 2:282 (recording debts).

### B.6 Searched for and **excluded** (not located in a Shia primary source, numbering unresolved, or spurious)

- «استنزلوا الرزق بالصدقة»: commonly cited as Nahj Saying 137. Search found it on al-islam.org and on islamplus.net (as "No. 494"), but **137 could not be confirmed**. Kept out until Check 1.
- «الرزق رزقان: رزق تطلبه ورزق يطلبك…»: numbering conflict (369 on wikifeqh), and possibly from the testament to Ibn al-Ḥanafiyya.
- «من رضي من الله باليسير من المعاش رضي الله منه باليسير من العمل»: search found only Sunni sources (al-Bayhaqī, reported weak). **Not located in al-Kāfī** during this task.
- Spurious or unsourced sayings are listed in C.1.

---

## C. Risks and notes

### C.1 False attributions to the Ahl al-Bayt (and secular look-alikes)

- **«لو كان الفقر رجلاً لقتلته»** ("If poverty were a man I would kill him"). Very widely attributed to Imam ʿAlī. An alkafeel.net Q&A traces it to a *contemporary* book (*ʿAlī Imām al-Muttaqīn*), cited in a footnote of *Sharḥ Iḥqāq al-Ḥaqq* 32:213. Treat it as having no early source and **reject**. https://forums.alkafeel.net/node/88757
- **«ما رأيت نعمة موفورة إلا وإلى جانبها حق مضيع»**. An alkafeel.net thread reports no source for it in the ḥadīth books (it came up next to the genuine Saying 328 on the same theme). **Reject.** https://forums.alkafeel.net/node/1040338
- **"Do not let your difficulties fill you with anxiety… it is only in the darkest nights that stars shine more brightly."** Credited to ʿAlī on quote sites with no source. Quote Investigator traces a similar image to Carlyle and other 19th–20th-century Western writers. **Reject.** https://quotewise.io/q/4vx3j4/ and https://quoteinvestigator.com/?p=10454
- **The same saying credited to the Prophet and to ʿAlī.** For «القناعة مال لا ينفد», cite exactly as the source does, including al-Raḍī's note.
- **Variant readings.** Saying 328 reads «مُتِّع» or «مُنِع» depending on the source. Store variants; do not silently pick one.
- **Secular look-alikes.**
  - "An investment in knowledge pays the best interest" is credited to Franklin, but the attribution is doubtful: https://barrypopik.com/blog/an_investment_in_knowledge
  - "Price is what you pay; value is what you get" is Buffett *crediting Graham*.
  - "Be fearful when others are greedy…" is genuine (Buffett, 1986 letter) but excluded for tone (see C.3).
- **Generated text.** Never let an LLM or a translator "fill in" a narration. LLMs readily produce plausible hadith-style sentences. Every religious string must be copied from a source at Check 1.

### C.2 Licensing

- **Qur'an Arabic (Tanzil).** Third-party reproductions describe it as CC BY 3.0, verbatim only, with attribution and a link to tanzil.net (e.g. https://harfnexus.pages.dev/attribution, https://tanzil.net/docs/_export/raw/credits). Confirm on tanzil.net. Do not "fix" diacritics.
- **Tanzil translations.** Mirrors say these are for **non-commercial use**; any other use requires permission from the translator or publisher (https://opus.nlpl.eu/Tanzil/corpus/version/Tanzil). A commercial or freemium app needs a licence.
- **Qarai.** Publisher: ICAS Press, London, with the Centre for Translation of the Holy Qur'an, Qom. Editions: 2003, 2005 (2nd revised), 2009 (3rd revised), per https://quran-archive.org/ali-quli-qarai. Wording differs between editions, so license and fix one. **The npm packages `@alkarartech/quran-english` and `quran-english-translation` label Qarai's text "MIT".** That grant does not come from the rights holder. These packages also contain PDF-extraction defects and verse misalignment (e.g. 94:5–6). **Do not use them.**
- **Shakir.** Published since 1983 by Tahrike Tarsile Qur'an (NY). Its provenance is disputed: academic and Ahmadiyya sources describe it as largely derived from Muhammad Ali's 1917 translation (https://gloqur.de/quran-translation-of-the-week-172-plagiarism-and-sectarianism-the-ahmadi-shii-sunni-trajectory-of-m-h-shakirs-the-holy-quran/, https://ahmadiyya.org/movement/shakir.htm). It also has harsh or interpretive renderings (51:22, 34:39). **Use it as a placeholder only.**
- **English translations of Nahj al-Balāgha and al-Kāfī** (e.g. the editions on al-islam.org and thaqalayn.net; Sarwar's al-Kāfī) are copyrighted. Either license them, or use the app's own translations, labelled as such and scholar-reviewed. The sample does the latter, with the published wording kept only as a reference.
- **Secular quotations.** Short attributed quotations are generally acceptable as quotation. Keep them short, attributed, and unaltered, and have counsel confirm for your jurisdictions.

### C.3 Tone guidance (non-preachy)

- Use the app's voice to invite, not command. Avoid "you must", guilt, shame and fear. Never attach harsh verses (e.g. 17:27, "the squanderers are the fellows of the Shaitans") to spending alerts or push notifications.
- **No prosperity theology.** Do not present charity or tawakkul as an investment strategy or a guaranteed return. Pair rizq content with effort and moderation: Q 3:159 (decide, then trust) and Letter 31 («أجمل في المكتسب»). Show 34:39 and 14:7 in full context.
- Do not imply that poverty or debt is a moral failing. Users in hardship will read these texts.
- Keep finance statements educational and general, not personal advice. Do not name products. Prefer "returns/gains" to "interest". Flag ribā-, insurance-, crypto- and leverage-related items for scholar review; Shia marjaʿ rulings differ, so the app should not issue fiqh positions.
- Treat sacred text with respect:
  - no Qur'an or narrations in ads, gamified "rewards" or celebratory animations;
  - excerpts marked with "…" and the full verse one tap away;
  - honorifics kept: «عليه السلام» / (ʿa), «صلى الله عليه وآله» / (ṣ);
  - a proper Uthmani font (e.g. KFGQPC or Amiri Quran);
  - Arabic is primary, and the English adds no claims the Arabic does not make.
- Avoid sectarian polemic. Shia sourcing does not need content against other schools.

### C.4 Other practical risks

- Search-located (L1) is **not** publication-ready. All 10 narrations and all 5 attributed secular quotes in this sample need Check 1 and Check 2 at L2/L3.
- Numbering drift (A.2) is the most common citation error. Enforce `numbering_system` and `edition` in the schema, and reject items that lack them.
- Mīzān al-Ḥikma and Biḥār al-Anwār are compilations. Citing them alone hides the original source, and its chain status.
- Re-verify the URLs before launch. Some (e.g. hadith.net post IDs) look unstable, so store edition-based citations as the primary reference and URLs as secondary.

---

## Sources returned by searches in this task (accessed 2026-12-15; pages not opened unless stated)

- Qur'an: corpus.quran.com/translation.jsp?chapter=65&verse=3 · quran.is/65/3 · quran-archive.org/ali-quli-qarai · harfnexus.pages.dev/attribution · opus.nlpl.eu/Tanzil/corpus/version/Tanzil · gloqur.de (Shakir trajectory) · ahmadiyya.org/movement/shakir.htm
- Datasets downloaded and inspected offline: npm `quran@0.0.9` (Tanzil Uthmani + en.shakir); npm `quran-cloud@1.0.0` (QuranEnc Uthmani); npm `@alkarartech/quran-english@1.0.0` (rejected: defects and an unfounded licence)
- Nahj al-Balāgha: thaqalayn.net/chapter/32/3/{33,67,229} · balagha.app/Sayings/{33,57,138,140,328,475} · hadith.net (Nahj 229, 328; Mīzān pages cited above) · islamplus.net/English/Hadith/OneHadith/{1012,1101,2525} · al-islam.org/ar/node/38191 · en.wikishia.net/view/List_of_Nahj_al-Balagha_Sermons · s-hadith.kashanu.ac.ir/article_111021_en.html
- al-Kāfī: thaqalayn.net/hadith/2/1/32/3 · thaqalayn.net/hadith/2/1/32/5 · hadith.net/en/n3680-e34300-p3.html · al-islam.org/node/103203 (al-Majlisī grading Q&A)
- Spurious sayings: forums.alkafeel.net/node/88757 · forums.alkafeel.net/node/1040338 · quotewise.io/q/4vx3j4/ · quoteinvestigator.com/?p=10454 · barrypopik.com/blog/an_investment_in_knowledge
- Secular: berkshirehathaway.com/letters/1988.html · novelinvestor.com/happy-hour-qualifying-forever/ · davidjwaldron.substack.com/p/an-enduring-investment-truth · monevator.com (2008 letter print) · jasonzweig.com/youre-not-paranoid-the-market-is-out-to-get-you/ · teachingamericanhistory.org/document/the-way-to-wealth/ · founders.archives.gov/documents/Franklin/01-07-02-0146 · gutenberg.org/files/766/766-h/766-h.htm
