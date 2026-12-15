# Iraq Stock Exchange (ISX) data: what is realistically deliverable

All sources accessed **2026-12-15**. Key: **[V]** = verified from a cited source (search extract); **[I]** = my inference; **[?]** = sources conflict or are unconfirmed.

## 1. Sources reached / not reached

**Not reached, so nothing below quotes them directly:** direct fetches of `www.isx-iq.net`, `www.isc.gov.iq` and `csd.gov.iq` failed with DNS "ENOTFOUND". This session's network allowlist is empty. The failure tells us nothing about whether those sites are online. The third-party GitHub repo `ReusX/isx-market` was also blocked (403, repo access not enabled). No other host could be fetched directly.

**How the "reached" sources were read:** every URL below was read through the web-search tool's extracts and summaries of the page, not as a full page. That includes the ISX pages, which the search engine had indexed. Treat every figure as "per the indexed page" and re-check it on the live site before shipping.

## 2. What ISX publishes

- **Daily trading bulletin [V].** Each session gets a numbered PDF, for example "Trading Session Wednesday 20/3/2024 – Bulletin No (56)": http://www.isx-iq.net/isxportal/files/20-3-2024-e124_3_3_10_52_41.pdf. Its tables give company name, code, previous average price, closing price, % change, traded volume and value, and list suspended companies. A 2023 bulletin shows, for example, Gulf Commercial Bank at 0.180 IQD, −5.26% (https://docs.publicnow.com/viewDoc?filename=116415\EXT\BC46C234A44378EFF6C117A5C2E55EB3256E0D97_D5FC85E964A800721B02FB15258B895B41FC2C50.PDF). File names end in "e" with a timestamp suffix. **[I]** The "e" probably marks the English edition alongside an Arabic one, and file names cannot be predicted without reading the listing page. The CSD mirrors bulletins back to 2016 (https://csd.gov.iq/en/daily-report-iraq-stock-exchange-trades-for-march-252024).
- **Market Reports listing [V].** The page lists "Daily Trading Report", "Daily News" and monthly reports in a downloadable table. The indexed copy showed entries up to 08/10/2026 and the notice "New ISX website is coming soon" (http://www.isx-iq.net/isxportal/portal/uploadedFilesList.html?currLanguage=en). A third-party pipeline describes fetching daily-report **workbooks** and monthly reports back to 2009 (https://github.com/ReusX/isx-market, extract only). **[?]** Whether the files are PDF or Excel is unconfirmed. Probably both.
- **Companies Guide [V]:** http://www.isx-iq.net/isxportal/portal/companyGuideList.html?currLanguage=en. The extract did not show the full contents.
- **Indices [V].** ISX60 closed 2025 at 983.31 and ISX15 at 1,194.94 (https://isc.gov.iq/en/news/2934). ISX15 is weighted by free-float market capitalisation (https://isc.gov.iq/en/news/2691).
- **Regulator (ISC) publications [V].** Since 26/01/2026 the ISC publishes a daily trading-bulletin summary covering indices, listed and traded companies, and Iraqi vs non-Iraqi trading (https://www.isc.gov.iq/en/news/2945). It also publishes Arabic weekly PDF bulletins, which warn that their figures may differ from the exchange's own bulletin because ISX amends contracts. The exchange's bulletin is therefore the authoritative one (https://isc.gov.iq/upload/2026/01/21/69709d8c547cd.pdf). The ISC site has Companies sections (Main Market, Secondary Market, Non-disclosing) and posts disclosures as news items: financial statements, AGM invitations and minutes (https://isc.gov.iq/en/news/2478).
- **Trading days and hours.** Trading runs Sunday–Thursday, five sessions a week, closed on religious holidays **[V]** (https://shafaq.com/en/Economy/ISX-trades-3M-over-the-week; https://www.iraq-businessnews.com/2026/05/26/iraq-stock-market-report-553/). Hours conflict **[?]**. Rabee Securities gives pre-open 9:30–10:00, continuous trading 10:00–13:00 and an extended session 13:00–13:30 (https://rs.iq/analysis/iraq-stock-exchange/). MarketHours.io gives 10:00–12:00 (https://markethours.io/market/isx). Twelve Data gives "Mon–Fri 10:00–12:00", which contradicts everything else (https://twelvedata.com/exchanges/xiqs).
- **Number of listed companies [?].**
  - 103 as of August 2026 per ADX/Tabadul (https://thearabianpost.com/iraq-exchange-enters-live-trading-on-tabadul/).
  - 104 on ISX plus 27 on OTC in an October 2026 Rabee weekly report (search summary; exact report URL not isolated, surfaced via https://www.iraq-businessnews.com/custom-search/page/2/?searchtext=auction).
  - ISC reported 118 companies "actively listed on trading platforms" in 2025 (https://www.iraq-businessnews.com/2026/01/22/iraq-stock-exchange-posts-booming-stats-for-2025/).
  - Range: about 103–131, depending on whether OTC, secondary-market and suspended companies are counted.
- **Trading system [V].** Electronic trading began in April 2009 on a Nasdaq OMX system (https://www.globenewswire.com/news-release/2009/04/28/4596/0/sv/Iraq-Stock-Exchange-launches-electronic-trading-system-powered-by-NASDAQ-OMX.html). Nasdaq X-stream replaced Horizon in November 2014 (https://mondovisione.com/media-and-resources/news/iraq-stock-exchange-launches-nasdaqs-x-stream-trading-technology-the-baghdad-20141111/). A 2019 agreement renewed the matching engine and CSD (https://www.nasdaq.com/press-release/nasdaq-and-the-iraq-stock-exchange-sign-new-market-technology-agreement-2019-11-06). An undated Nasdaq Q&A covers an Eqlipse CSD upgrade (https://www.nasdaq.com/articles/fintech/qa-iraq-stock-exchange-infrastructure-modernization-nasdaq-eqlipse-csd). ISX went live on ADX's Tabadul hub on 29 September 2026 (https://www.wam.ae/en/article/c2holmv-iraq-stock-exchange-officially-joins-tabadul).
- **Currency, ticks and limits.** Prices are in IQD, often below 1 dinar, e.g. 0.170 **[V]** (Rabee weekly tables on iraq-businessnews.com; surfaced with https://www.iraq-businessnews.com/2026/12/11/iraq-stock-market-report-580/ — exact week not isolated). I found no official tick or lot-size table. Rabee says ticks and lots are set per security by ISX guidelines and uses 0.01 IQD only as an example (https://rs.iq/how-does-price-increment-tick-size-affect-investors-in-the-iraq-stock-market/). Daily price limits were ±5% from 1 March 2026, then −10%/+25% from 24 May 2026 on all platforms except OTC **[V, secondary only]** (https://www.iraq-businessnews.com/2026/03/06/iraq-stock-market-report-541/; https://www.iraq-businessnews.com/2026/05/26/iraq-stock-market-report-553/).

## 3. Licensing & terms

- **ISX disclaimer [V]** (http://www.isx-iq.net/isxportal/portal/disclaimer.html?currLanguage=en):
  - ISX owns the copyright in the site's content.
  - Users may copy, print or download content only "for personal use or for use within your company or organization".
  - Use of ISX marks needs prior written consent.
  - ISX gives no guarantee of accuracy or timeliness, and the terms can change without notice.
  - The footer reads "© 2009".
- **No official public API found.** IQWealth, a third party, states that ISX has no public API (https://iraqsm.com/en/developers). I invented no endpoints.
- **Official vendor arrangements found:**
  - DirectFN/Mubasher began distributing real-time and delayed ISX data in June 2011 (https://www.zawya.com/en/press-release/iraq-stock-exchange-and-directfn-mubasher-launch-real-time-market-data-information-xfkwskm1).
  - I found no ISX vendor fee schedule or redistribution policy. **[I]** Licensing has to be negotiated directly with ISX.
- **Third-party coverage:**
  - Mubasher has ISX stock pages (https://english.mubasher.info/markets/ISX/stocks/IBSD). Its terms allow downloads for personal use only and bar commercial use without a permit (https://english.mubasher.info/s/Terms).
  - Investing.com has ISX60 and Iraq equities pages. It reserves the data's IP to providers and exchanges and bars reuse without written permission (https://www.investing.com/equities/iraq).
  - Twelve Data lists ISX (MIC code XIQS) with end-of-day delay (https://twelvedata.com/exchanges/xiqs). I did not check its redistribution terms.
  - Bloomberg exchange code "IQ", per a third-party mapping (https://www.inforeachinc.com/bloomberg-exchange-code-mapping).
  - I found no evidence of ISX coverage by LSEG/Refinitiv, TradingView or FactSet (FactSet's MENA schedule excerpt lists ADX and DFM only: https://go.factset.com/hubfs/Website_Downloads/Third-party%20Terms/mena%20stock%20exchange.pdf).
- **IQWealth (iraqsm.com)** is a local third party, not ISX:
  - It sells ISX data via API, Excel and a quote-based "data licence" (https://iraqsm.com/en/console).
  - Its Pro plan is 5,000 IQD/month and may cover only financial statements (https://iraqsm.com/en/pro).
  - It disclaims accuracy (https://iraqsm.com/en/legal).

## 4. Corporate actions and dividends

- **Where they are announced [V]:**
  - Dividends are approved at general assemblies.
  - ISX suspends a company's trading before its AGM and resumes it afterwards. Bonus and rights issues are frequent: for example a 6.05% bonus issue at Credit Bank of Iraq and a 30% bonus issue at National Bank of Iraq.
  - The ISC suspends companies that miss disclosure deadlines.
  - These appear in ISC news items, ISX bulletins and "Daily News", and Rabee weekly reports.
  - Sources: https://www.iraq-businessnews.com/2026/07/03/iraq-stock-market-report-558/; https://isc.gov.iq/en/pages/394; https://www.iraq-businessnews.com/2025/03/28/iraq-stock-market-report-493/.
- **Can they be captured reliably? [I]** Not automatically. They arrive as unstructured Arabic or English news text and PDFs, there is no structured feed, and dates and ex-dates are inconsistent. Bonus issues change share counts, which directly affects "My Stocks". The safe design is for the user to record them, with the source.

## 5. Delivery options compared

| Option | Legality/terms | Reliability | Freshness | Effort | Risk |
|---|---|---|---|---|---|
| (a) Manual price entry with "last updated" stamp and source note | No third-party data, so no terms issue | Exactly as good as the user's input | User-controlled; staleness shown | Low | Very low. Never fabricates. |
| (b) User-triggered fetch of the official bulletin, parsed on device | Grey area [I]. Plausibly "personal use" under the ISX disclaimer because the user's own device downloads it and no developer server redistributes it. No written permission. | Fragile: unpredictable file names, PDF/workbook layout changes, "new website coming soon", ISX may amend contracts | End of day, Sunday–Thursday | Medium–high (PDF parsing, AR/EN) | Medium: silent misparse could show wrong prices. Needs strict validation. |
| (b′) User downloads the bulletin in a browser and imports the file; app parses it locally | Lowest-risk automated path [I] | Same parser fragility | End of day | Medium | Low–medium |
| (c) Licensed vendor feed (ISX direct, Mubasher/DirectFN, IQWealth, Twelve Data) | Clean only with a contract that allows app redistribution | High | End of day or delayed | High: needs a backend and contract; breaks "offline/private" | Cost unknown (quote-based) |
| (d) Curated, bundled company list (ticker, AR/EN name, sector, platform) shipped with releases | Factual reference data; low risk [I]. Ask ISX for consent to be safe. | Good between releases | Months stale: listings, suspensions and name changes drift | Low–medium | Low if dated "as of" |
| (e) "Open official source" deep links (bulletin/ISC pages) | No copying | Depends on the site | Live | Very low | Very low |

## 6. Recommendation for an offline-first app [I]

1. **Ship v1 as (d) + (a) + (e).**
   - Bundle the company list with an "as of" date and its source.
   - "My Stocks" holds the user's transactions, manually entered prices, dividends and bonus issues. Each value has its own timestamp and a source field.
   - Link to the official bulletin.
   - Show "no price yet" rather than any placeholder. Show a "stale" badge after N trading days.
2. **Market tab in v1:** company directory (ticker, name, sector, platform), the user's own price history (entered manually), and links out. Leave out market-wide prices, indices and announcements unless the user supplied them.
3. **v2 option:** (b′) local import of the official daily bulletin, with sanity checks before accepting it:
   - the date matches;
   - the tickers are known;
   - the price change is within the limit band.
   Label imported values "Source: ISX bulletin No. X, dd/mm/yyyy". Never back-fill or interpolate.
4. Pursue (c) only if live market-wide data becomes a core requirement, and get written ISX or vendor permission first.

## 7. Open questions for the owner

1. Is "Market" required to show market-wide prices and indices, or is a company directory plus the user's own data acceptable for v1?
2. Will you write to ISX (and the ISC) for written permission to parse or redistribute bulletin data? Their disclaimer limits use to personal or internal use.
3. Is any network call acceptable, even user-triggered? This decides between (b) and (b′).
4. Should OTC and secondary-market companies be in the bundled list?
5. Budget appetite for a quote-based licence (IQWealth/Mubasher), which would also need a server?
6. Should bonus and rights issues adjust the cost basis automatically from user-entered ratios, or be logged only?
7. Can someone with access verify the live isx-iq.net pages? File formats, current hours and the "new website" status were not directly confirmed.
