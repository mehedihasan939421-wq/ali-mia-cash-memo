# Ali Mia Cash Memo
আলী ইলেকট্রিক ও প্লাম্বার — বাংলা Android ক্যাশ মেমো।
- দোকান ও ক্রেতার তথ্য, ক্যালেন্ডার থেকে দিন/মাস/সাল নির্বাচন, পণ্যের বিবরণ, পরিমাণ ও টাকা।
- টাকার যোগফল, জমা, বাকি/ফেরত স্বয়ংক্রিয় হিসাব।
- ফোনে অটো সেভ, পুরোনো মেমো সম্পাদনা, নীল-সোনালি নমুনা অনুযায়ী PNG গ্যালারিতে সেভ ও শেয়ার।
- Android 6.0+; অফলাইন। অ্যাপ আনইনস্টল বা ডেটা ক্লিয়ার করলে স্থানীয় তথ্য হারাতে পারে। PNG আলাদাভাবে সংরক্ষণ করুন।
- পরিমাণ ও সারির মোট টাকা আলাদাভাবে লিখতে হবে; ইউনিট মূল্য স্বয়ংক্রিয় গুণ করা হয় না।
## Build
JDK 17, Android SDK 35, Gradle 8.9: gradle :app:assembleDebug :app:lintDebug
GitHub Actions builds a debug APK artifact. Device testing is still required. Built-in blue and gold artwork is drawn by Canvas; no image selection, storage permission or external image required. Product illustrations are recreated from the supplied design, not pixel-identical. PNG layout extends for more rows; very tall images are scaled to limit memory. Debug signing may differ between builds; do not uninstall before backing up old data.

Version 1.5: PNG contains only nonblank product rows, automatically renumbered; table and lower artwork move upward with fewer rows. The decorative banner stays, without the cash memo title.

Version 1.6: updated PNG subtitle: অভিজ্ঞ মিস্ত্রি দ্বারা ইলেকট্রিক ও প্লাম্বার কাজ করানো হয়।

Version 1.7: each saved memo has a delete button with a separate confirmation; deleting the open memo starts an unsaved new draft, rather than recreating the deleted record. Existing exported PNGs are not deleted.

Version 1.8: removed the empty center plate and its side lightning symbols. The gold ribbon is continuous and memo/date/customer/table positions moved up 35 layout units.

Version 1.9: PNG table uses shared column boundaries, horizontal and vertical grid lines, centered headers and data, and row heights measured from wrapped text with padding. Existing filled-row filtering remains unchanged.

Version 2.0: Kalpurush is used for the app's text fields, labels, buttons and PNG rendering, with synthesized bold headings. Native Android controls may retain system fonts. Before a local build run `bash scripts/prepare-font.sh`; CI prepares and checks the embedded font automatically. Font source: Tanbin Islam Siyam (OmicronLab), https://github.com/potasiyam/Kalpurush, SIL Open Font License; the license is bundled in the APK.

Version 2.1: removed both signature labels and dotted lines; compacted the footer while preserving the blue-gold border, product art, totals and Kalpurush font.

Version 2.2: PNG shop title uses larger Kalpurush text (up to 64 layout pixels versus 51 previously), with explicit synthetic bold, center alignment and single-line fitting. Other layout and functions unchanged.

Version 2.3: product-entry form is a boxed table with fixed aligned columns (serial, description, quantity, amount, delete) inside a horizontal scroll view. Swipe left/right to reach every cell on narrow screens. All entry text is centered; long product descriptions wrap inside their own cells. Existing auto-save and row deletion behavior is retained.

Version 2.4: three persistent product-entry pages are available, each with 10 aligned boxed rows. Page navigation switches between pages; the add-product action focuses the first blank description cell on the current page. Row deletion clears that slot without shifting other products. Totals and PNG export include filled products across all pages.

Version 2.5: replaced the three side-by-side page buttons with a single Bengali-font dropdown selector. Users can choose page 1, 2 or 3 from the dropdown; switching pages saves the selected page and keeps all page data, totals and PNG export behavior intact.

Version 2.6: serial numbers restart from 1 on each product-entry page. The app table shows 1–10 on every page, and the combined PNG export also resets numbering at each original 10-row page boundary, even when blank rows are omitted.

Version 2.7: first page is prefilled with the user's 23 PVC/CPVC product names; only quantity and amount are editable there. Pages 2 and 3 remain 10-row editable pages. Old 10-row-per-page memos are migrated to the new page layout without discarding entered quantities, amounts, or descriptions. PNG numbering resets per page.

Version 2.8: the second page is prefilled with the user's 32 specified PVC/electrical product names; only quantity and amount are editable on pages 1 and 2. Page 3 keeps 10 editable product rows. Page numbering restarts at 1 on each page. Existing saved memos are migrated from both earlier 10+10+10 and 23+10+10 layouts while preserving entered quantities and amounts.

Version 2.9: 23, 32 and 27 preset products on the three pages respectively. All descriptions are read-only; existing custom descriptions and quantities/amounts are retained when older memos are loaded. Unused preset rows are omitted from PNG export. Serial numbers restart on each page. New memos contain the full requested catalogs.

Version 3.0: any combination of the 82 preset products can be entered across the three pages. PNG export filters to rows with both quantity and amount, preserves catalog order, and numbers the resulting rows consecutively from 1. Displayed and exported totals use the same selected-product filter; partial rows remain saved but are excluded. The app's page-local numbering is unchanged.

Version 3.1: adds a fourth fixed catalog page with the user's 44 MK/electrical product names. The four page capacities are 23, 32, 27 and 44 (126 total). Only quantity and amount are editable. PNG exports only products with both fields completed across all four pages, in page order, with a continuous serial starting at 1. Existing memo data is preserved while appending the fourth-page rows.

Version 3.2: adds page 5 with the user's 22 wire/tape product descriptions. Five page capacities: 23, 32, 27, 44 and 22 (148 total). Product descriptions are fixed; only quantity and amount are editable. PNG exports only rows with both quantity and amount filled, across all five pages in page order, continuously numbered from 1. Existing memo rows are preserved and the fifth page is appended during migration.

Version 3.3: responsive home screen for small and large Android phone displays, tablets and resizable windows. Product table columns calculate from available app width and wrap long Bengali product descriptions; horizontal scrolling remains as a fallback on very narrow screens. Buttons and date selector wrap to avoid clipping. Supports Android 6.0 (API 23) and newer; APK is a universal debug build without ABI splits. Physical-device testing is still required.


Version 3.4: replaces the old lower-left vector product illustrations in exported PNG memos with the two supplied transparent product photos (white-and-gold toilet and blue water-pump motor). Both are bundled in app assets and drawn with aspect-preserving contain-fit, so neither image is cropped. The original award badge, memo totals, table, Kalpurush font and blue-gold border remain in place. No photo picker or network access is required.


Version 3.5: removes the two product-photo backing cards, borders and the oval ground shadow from exported PNG memos. The toilet and water-pump cutouts are drawn directly on the memo canvas with transparent pixels preserved and contain-fit scaling, so neither is cropped. The five product pages, page/catalog data, Kalpurush font, memo calculations, autosave, responsive layout, totals and award badge remain unchanged. The whole PNG page keeps its normal light memo background; only the product-photo backgrounds and shadows are removed.

Version 3.6: replaces the low-resolution blue water-pump illustration in exported PNG memos with the user's supplied high-resolution transparent blue 1.0 HP motor photo. The image is bundled locally as encoded WebP segments and decoded offline by the app; alpha transparency is preserved and the full motor is drawn using contain-fit without cropping. The existing toilet artwork, award badge, memo layout, five product pages, calculations, autosave and responsive UI are retained.


Version 4.2: replaces the 320x213 motor image with a clearer 384x256 optimized transparent WebP prepared from the user's supplied 1536x1024 water-pump photo. The alpha channel is preserved and the existing contain-fit drawing keeps the full motor uncropped, without a photo background or shadow. CI decodes the embedded image and verifies its minimum dimensions and transparency before building and publishing the APK. The app's memo data, product catalog, calculations, autosave, responsive layout, toilet image and PNG export remain unchanged.


Version 4.3: replaces the first page's old PVC/CPVC catalog with the user's 22 supplied CPVC-UPVC product names and labels the first page CPVC-UPVC. The final 23rd row is a blank, editable custom-product slot. During catalog migration, unused old preset rows are updated, while descriptions with entered quantities or amounts are preserved so existing memo history is not silently relabeled. The other four pages, totals, autosave, PNG export, Kalpurush font and product artwork remain unchanged. The clearer 384x256 transparent water-pump WebP is retained.


Version 4.4: the CPVC-UPVC first page contains exactly 22 rows for its 22 preset products; no extra or blank 23rd row is displayed. The other four fixed catalog pages also use capacities matching their product counts (32, 27, 44 and 22). Older saved memos are migrated from the previous 23+32+27+44+22 layout to the exact 22+32+27+44+22 layout; any used/custom former 23rd-row data is archived in the memo file without appearing as an active bill row or affecting current totals. Existing page data is shifted without loss. Emulator tests verify exact row counts, page offsets, legacy migration and product images.


Version 4.5: keeps the first page CPVC-UPVC at exactly 22 products and replaces the second-page preset catalog with the user's 26 supplied products. The second page is named Pvc-cpvc-upvc and contains exactly 26 rows. The total active catalog now has 141 rows (22 + 26 + 27 + 44 + 22). On migration from earlier layouts, old second-page rows and their entered values are archived inside the memo rather than being relabeled as different products or counted in the new totals. The third, fourth and fifth pages are shifted to their new row offsets without losing data. Emulator tests verify both plumbing catalogs, page labels, row counts, migration, and bundled product images.


Version 4.6: keeps CPVC-UPVC at 22 products and replaces the second page with the user's 26 supplied products under the name Pvc-cpvc-upvc. The previous second-page entries, including quantities and amounts, are discarded and are not archived. The new second page starts with empty quantity and amount fields. Existing third, fourth and fifth page product and entered data are retained. Emulator tests cover exact row counts and migration from both earlier 23+32+27+44+22 and 22+26+27+44+22 layouts.


Version 4.7: keeps page 1 CPVC-UPVC at 22 products and page 2 Pvc-cpvc-upvc at 26 products. Replaces page 3 with the user's exact 37-product list and names it pvc-cpvc-upvc. Old third-page descriptions, quantities and amounts are discarded, not archived; the new third page starts blank in the quantity and amount columns. The second page in version 4.6 is retained, and fourth/fifth-page data is shifted safely to the new positions. The active catalog now contains 151 rows (22 + 26 + 37 + 44 + 22). Emulator tests cover exact row counts, all three plumbing catalogs, migration from previous memo layouts and bundled product images.


Version 4.8: keeps the first three catalogs at 22, 26 and 37 products; replaces the old fourth-page catalog with the user's exact 30-item UPVC list and names page 4 `upvc`. The previous fourth-page descriptions, quantities and amounts are discarded, not archived. The fifth page and its entered values are moved from the old row offset to the new offset after the 30 UPVC rows. Page-local serial numbers restart at 1 on every page. The new memo has exactly 137 product rows (22 + 26 + 37 + 30 + 22). Migration tests cover saved memos from layout versions 7, 8, 9 and 10; Android emulator tests are now required to pass before publishing the APK.


Version 4.9: keeps the first four product pages unchanged (22 + 26 + 37 + 30 rows) and replaces the fifth page with the user's exact 30 plumbing products. Page 5 is named `প্লাম্বিং হিসাব`. All previous fifth-page descriptions, quantities and amounts are discarded, not archived. The first four pages and their existing data remain intact. The memo contains exactly 145 active product rows (22 + 26 + 37 + 30 + 30). Page 5 numbering restarts at 1. Migration tests cover version 11 and older saved memo layouts.


Version 4.10: adds page 6 named `ইলেকট্রিক মাল`, using the same memo table design and the exact 38 products supplied by the user. The quantity and amount cells start blank. The previous five pages and their saved data are preserved during version 12 to 13 migration. The memo contains exactly 183 active rows (22 + 26 + 37 + 30 + 30 + 38). Page 6 numbering restarts at 1.


Version 4.11 fixes the six-page selector by opening a full selection dialog, ensuring all six page names including `ইলেকট্রিক মাল` are visible and selectable without relying on a clipped dropdown popup. All six catalogs and saved data remain intact (183 product rows total).


Version 4.12: adds page 7 named `ইলেকট্রিক মাল-২`, using the same memo table design and the exact 22 products supplied by the user. Quantity and amount cells start blank. The previous six pages and their saved data are preserved during version 13 to 14 migration. The memo contains exactly 205 active product rows (22 + 26 + 37 + 30 + 30 + 38 + 22). Page 7 numbering restarts at 1.


Version 4.13 corrects the seven-page migration test assertion and explicitly checks that the seventh catalog is seeded when migrating a version 12 memo. App behavior and all seven product catalogs remain as in version 4.12.


Version 4.14: adds page 8 named `ইলেকট্রিক মাল-৩`, with the exact 46 products supplied by the user. It uses the same memo table design and has one row per product, with quantity and amount initially blank. Version 14 to 15 migration preserves all seven previous pages and saved entries. The memo contains exactly 251 active product rows (22 + 26 + 37 + 30 + 30 + 38 + 22 + 46). Page 8 numbering restarts at 1.


Version 4.15: long-list PNG export now renders anti-aliased Kalpurush text and vector table lines at up to 3x resolution (3168px wide for typical long lists), with an adaptive memory cap for very long lists. It never downsamples below the original 1056px layout. The PNG is lossless; an opaque RGB bitmap keeps memory use bounded. Adds an instrumentation test for 56-row HD PNG dimensions. Existing eight pages and memo data are unchanged.


Version 4.16: replaces the second action button `HD PNG সেভ` with `PDF শেয়ার`. The PDF contains the complete memo artwork and all selected product rows, quantities, amounts, totals and footer artwork, using the same high-resolution memo rendering embedded in a PDF. Very long memos are split into safe-height pages. The first `সেভ করুন` action is unchanged, and the third `HD PNG শেয়ার` action remains unchanged. The content provider now supports read-only PNG and PDF sharing with the correct MIME types. Adds an instrumentation test for PDF signature and content-provider access.


Version 4.17: PDF export now draws the memo directly on the Android PDF canvas instead of embedding a full-page bitmap. Bengali/English text, table text, table fills and grid lines, header/footer shapes, borders and totals remain vector-rendered for sharp zooming. Only the supplied toilet and water-pump product photographs remain raster images. The HD PNG renderer, 3168px normal long-list output, and HD PNG Share action are unchanged. Instrumentation coverage checks PDF font resources, limits embedded images to the product artwork, verifies the PDF content-provider MIME type, and retains the existing PNG-resolution assertion. Physical-device testing is still required to confirm share-sheet behavior and visual output.


Version 4.18: PDF Share now exports A4 portrait pages (595 x 842 pt) with automatic row pagination. Shop/memo/customer header and the table column heading repeat on every page; product rows are never split between pages; the product artwork, totals and decorative footer appear only on the final page. PDF text, table cells and lines remain vector-rendered. Existing HD PNG rendering and HD PNG Share are unchanged. Instrumentation coverage checks that a 48-row memo produces three A4 portrait pages and that the PDF uses vector font resources without flattening the full memo into a single raster image. Physical-device visual/share verification is still required.


Version 4.19: PDF Share is a plain A4 portrait document with white background, black vector Bengali/English text, and a simple black table. No logo, product photos, decorative artwork, or embedded raster images are included in the PDF. Product rows paginate automatically without splitting; the shop/customer header and table heading repeat on each page; totals appear on the last page. The existing HD PNG renderer, product artwork, and HD PNG Share action are unchanged. Instrumentation verifies 48 rows across three A4 portrait pages, vector font resources, and zero raster images in the PDF.


Version 4.20: The PDF shop name, memo details, customer information and table column headings appear on the first page only. Continuation pages start directly with product rows and do not repeat the header or column headings. Product serial numbers continue sequentially across every PDF page; totals appear on the last page. The PDF remains a plain white A4 portrait document with black vector text and a simple table, without raster images or artwork. Existing HD PNG rendering, artwork and HD PNG Share are unchanged. Instrumentation verifies 48 product rows across two A4 portrait pages, continuous serial values 1, 23 and 48 across the page break, vector font resources and zero embedded raster images in the PDF.


Version 4.21: Updated the first-page PDF header. Removed the centered "ক্যাশ মেমো" heading, moved the date to the right-hand position aligned with the customer mobile row, and increased the shop title size and bold weight. The PDF remains plain white A4 portrait with black vector text and a simple table. Continuation pages do not repeat the shop/customer header or table heading; product serials remain continuous; totals appear on the last page. HD PNG artwork and sharing are unchanged.


Version 4.22: The first-page PDF date is placed in the far-right red-marked area and right-aligned on the same baseline as the customer mobile number. The shop mobile number remains in its existing right-side contact field. The shop title uses the full available header width, large bold Kalpurush text, and a single-line fit routine that shrinks safely instead of wrapping or clipping. Every A4 portrait page has an exact 9 mm outer margin on all four sides. PDF text and table remain vector content with no raster images. Continuation pages omit the first-page header and table heading; serial numbering remains continuous; totals appear on the last page. HD PNG artwork and sharing are unchanged.


Version 4.23: All information inside the first-page PDF header/customer area is larger (32px source size), bold, single-line and safely fitted so it does not wrap or clip. Three aligned rows show shop address with shop phone, memo number with date, and customer name with customer mobile. Customer mobile is moved to the right side, aligned to the same right edge as the date and shop phone. The shop title remains full-width and bold. Every A4 portrait page keeps an exact 9 mm outer margin on all four sides. PDF text and table remain vector content with no raster images. Continuation pages omit the first-page header and table heading; serial numbering remains continuous; totals appear on the last page. HD PNG artwork and sharing are unchanged.


Version 4.24: The customer mobile number is moved to the left column below the customer name. The PDF product table uses separate, larger and bold vector text layouts: 31px headers and 29px body text, with row heights measured to fit wrapped product names without clipping. Totals labels and values are also larger and bold. The HD PNG artwork, table typography, and sharing remain unchanged; PDF-only layouts and pagination are separate from PNG rendering. The first-page shop title and header layout remain as in 4.23. Every A4 portrait page keeps a 9 mm outer margin. Continuation pages omit the first-page header and table heading; serial numbering remains continuous; totals appear on the last page.


Version 4.25: The PDF shop title is larger (92px source size), bold, centered and fitted across the full page width without clipping. Directly below it, the exact requested subtitle reads: অভিজ্ঞ মিস্ত্রি দ্বারা ইলেকট্রিক এবং প্লাম্বার কাজ করানো হয়. The subtitle is centered, black and medium size (30px). The header divider is moved below the subtitle while the information section and table retain clear spacing. Customer mobile stays on the left below customer name; shop phone and date stay on the right. PDF table typography remains larger and bold with measured row heights. A4 portrait, 9 mm margins, vector text/table, continuous serial numbering and header-free continuation pages remain. HD PNG design, artwork, text and sharing are unchanged.


Version 4.26: Payment summary logic is corrected consistently in the app, PDF and HD PNG. When the deposit field is blank, the deposit value stays blank and the final row reads মোট টাকার পরিমাণ with the full bill total. When bill total exceeds the entered deposit, the final row reads মোট বাকি টাকার পরিমাণ and shows total minus deposit. When deposit exceeds bill total, it reads মোট টাকা (ফেরত) and shows deposit minus total. When equal, it reads মোট বাকি টাকার পরিমাণ and shows zero. An explicitly entered zero is treated as a deposit value, so the full bill remains due. Existing PDF title/subtitle, large vector table text, A4 portrait, 9 mm margins, continuous serial numbering and header-free continuation pages remain. HD PNG layout/artwork remain unchanged; only the total labels/values follow the new logic.


Version 4.27: The launcher icon now uses the exact user-approved electric/plumbing artwork: navy rounded-square background, white electrical plug and faucet, yellow lightning bolt and cyan water drop. It is vector-drawn for crisp rendering at every Android launcher density, with a separate adaptive foreground/background for Android 8.0+ and legacy vector launcher resources for older supported Android versions. The icon is set in the application manifest as both standard and round icon. The PDF header, payment summary logic, PDF/vector table, 9 mm margins, HD PNG design and all existing functions are unchanged.

Version 4.28: Android app launcher label is ইলেকট্রিক হিসাব. The icon, package ID, memo data format, PDF/PNG shop title and existing features are unchanged.

Version 4.29: Manual JSON backup and restore through Android Storage Access Framework. Choose the phone's internal storage or Download folder to keep a local copy. Backup contains saved memo records (including customer contact data, unencrypted); keep it private. Restore validates the file before writing, merges new memo IDs, and skips existing IDs without overwrite. Exported PDF and PNG files are not included. No automatic cloud sync.

Version 4.30 (superseded): briefly introduced direct Google Drive Upload using Google Identity Services and the Drive API. This direct integration is removed in version 4.31.


Version 4.31: removes the direct Google Drive Upload button, OAuth authorization flow, Drive API upload implementation, Google Play Services authentication dependency and Drive setup instructions. The existing mobile JSON backup and restore actions remain available through Android's file picker. Save the backup to the phone's internal storage or Download folder for a device-local copy. Existing memo records and the backup file format are unchanged. Restore still validates the selected backup, adds only new memo IDs and leaves existing memos unchanged. No cloud upload or automatic sync is performed by the app.


Version 4.39: changes only the first-page PDF header colors: the shop title is blue, the address line is pink, and the craftsman mobile number line is yellow/gold for legibility. The HD PNG renderer and its existing colors/layout are unchanged. Other app behavior and saved memo data are preserved.


Version 4.40: changes only the PDF craftsman mobile number line to green (#008000). The PDF shop title remains blue and the address line remains pink. HD PNG colors and layout remain unchanged. Other app behavior and saved memo data are preserved.
