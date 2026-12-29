package com.example.data.ibadah

import com.example.core.model.DoaCategory
import com.example.core.model.DoaItem
import com.example.core.model.DzikirItem
import com.example.core.model.DzikirMode
import com.example.core.model.TasbihPreset

object IbadahContentCatalog {

    val tasbihTargetOptions: List<Int> = listOf(33, 34, 99, 100, 1000)

    val tasbihPresets: List<TasbihPreset> = listOf(
        TasbihPreset(
            id = "subhanallah",
            title = "Subhanallah",
            arabicText = "سُبْحَانَ اللَّهِ",
            transliteration = "Subḥānallāh",
            translation = "Maha Suci Allah",
            defaultTarget = 33,
            reference = "HR. Muslim no. 597 & Bukhari no. 843"
        ),
        TasbihPreset(
            id = "alhamdulillah",
            title = "Alhamdulillah",
            arabicText = "الْحَمْدُ لِلَّهِ",
            transliteration = "Al-ḥamdu lillāh",
            translation = "Segala puji bagi Allah",
            defaultTarget = 33,
            reference = "HR. Muslim no. 223 & 597"
        ),
        TasbihPreset(
            id = "allahu_akbar",
            title = "Allahu Akbar",
            arabicText = "اللَّهُ أَكْبَرُ",
            transliteration = "Allāhu akbar",
            translation = "Allah Maha Besar",
            defaultTarget = 33,
            reference = "HR. Muslim no. 597"
        ),
        TasbihPreset(
            id = "astaghfirullah",
            title = "Astaghfirullah",
            arabicText = "أَسْتَغْفِرُ اللَّهَ",
            transliteration = "Astaghfirullāh",
            translation = "Aku memohon ampun kepada Allah",
            defaultTarget = 33,
            reference = "HR. Muslim no. 591"
        ),
        TasbihPreset(
            id = "tahlil",
            title = "La ilaha illallah",
            arabicText = "لَا إِلَهَ إِلَّا اللَّهُ",
            transliteration = "Lā ilāha illallāh",
            translation = "Tiada sesembahan yang berhak disembah selain Allah",
            defaultTarget = 100,
            reference = "HR. At-Tirmidzi no. 3383, Ibnu Majah no. 3800"
        ),
        TasbihPreset(
            id = "hauqalah",
            title = "La hawla wa la quwwata illa billah",
            arabicText = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            transliteration = "Lā ḥawla wa lā quwwata illā billāh",
            translation = "Tiada daya dan tiada kekuatan melainkan dengan pertolongan Allah",
            defaultTarget = 33,
            reference = "HR. Bukhari no. 4205, Muslim no. 2704"
        ),
        TasbihPreset(
            id = "shalawat",
            title = "Shalawat",
            arabicText = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ",
            transliteration = "Allāhumma ṣalli 'alā Muḥammadin wa 'alā āli Muḥammad",
            translation = "Ya Allah, limpahkanlah rahmat kepada Nabi Muhammad dan keluarga Nabi Muhammad",
            defaultTarget = 100,
            reference = "HR. Bukhari no. 3370, Muslim no. 406"
        )
    )

    fun getPresetById(id: String): TasbihPreset =
        tasbihPresets.firstOrNull { it.id == id } ?: tasbihPresets.first()

    val morningDzikir: List<DzikirItem> = listOf(
        DzikirItem(
            id = "pagi_ayat_kursi",
            mode = DzikirMode.PAGI,
            orderIndex = 1,
            title = "Ayat Kursi",
            arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            transliteration = "Allāhu lā ilāha illā huwal-ḥayyul-qayyūm, lā ta'khużuhū sinatuw wa lā naum, lahū mā fis-samāwāti wa mā fil-arḍ, man żallażī yasyfa'u 'indahū illā bi'iżnih, ya'lamu mā baina aidīhim wa mā khalfahum, wa lā yuḥīṭūna bisyai'im min 'ilmihī illā bimā syā', wasi'a kursiyyuhus-samāwāti wal-arḍ, wa lā ya'ūduhū ḥifẓuhumā, wa huwal-'aliyyul-'aẓīm.",
            translation = "Allah, tidak ada tuhan selain Dia, Yang Maha Hidup lagi terus-menerus mengurus makhluk-Nya. Tidak mengantuk dan tidak tidur. Milik-Nya apa yang di langit dan di bumi. Tidak ada yang dapat memberi syafaat di sisi-Nya tanpa izin-Nya...",
            targetCount = 1,
            reference = "QS. Al-Baqarah: 255 • HR. An-Nasa'i ('Amalul Yaum wal Lailah), Al-Hakim I/562"
        ),
        DzikirItem(
            id = "pagi_muawwidzat",
            mode = DzikirMode.PAGI,
            orderIndex = 2,
            title = "Surah Al-Ikhlas, Al-Falaq & An-Nas",
            arabicText = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ",
            transliteration = "Qul huwallāhu aḥad. Allāhuṣ-ṣamad. Lam yalid wa lam yūlad. Wa lam yakul lahū kufuwan aḥad. (Dilanjutkan Surah Al-Falaq & An-Nas masing-masing 3x)",
            translation = "Katakanlah (Muhammad): Dialah Allah Yang Maha Esa. Allah tempat meminta segala sesuatu. Dia tidak beranak dan tidak pula diperanakkan. Dan tidak ada sesuatu yang setara dengan Dia. (Dibaca beserta Surah Al-Falaq dan An-Nas masing-masing 3 kali).",
            targetCount = 3,
            reference = "QS. Al-Ikhlas, Al-Falaq, An-Nas • HR. Abu Dawud no. 5082, Tirmidzi no. 3575"
        ),
        DzikirItem(
            id = "pagi_ashbahna",
            mode = DzikirMode.PAGI,
            orderIndex = 3,
            title = "Dzikir Memasuki Waktu Pagi",
            arabicText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Aṣbaḥnā wa aṣbaḥal-mulku lillāh, wal-ḥamdu lillāh, lā ilāha illallāhu waḥdahū lā syarīka lah, lahul-mulku wa lahul-ḥamdu wa huwa 'alā kulli syai'in qadīr.",
            translation = "Kami telah memasuki waktu pagi dan kerajaan hanya milik Allah, segala puji bagi Allah. Tidak ada tuhan yang berhak disembah selain Allah Yang Maha Esa, tiada sekutu bagi-Nya. Milik-Nya kerajaan dan pujian, dan Dia Mahakuasa atas segala sesuatu.",
            targetCount = 1,
            reference = "HR. Muslim no. 2723 (Hisnul Muslim)"
        ),
        DzikirItem(
            id = "pagi_bika_ashbahna",
            mode = DzikirMode.PAGI,
            orderIndex = 4,
            title = "Doa Penyerahan Diri di Pagi Hari",
            arabicText = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
            transliteration = "Allāhumma bika aṣbaḥnā, wa bika amsainā, wa bika naḥyā, wa bika namūtu, wa ilaikan-nusyūr.",
            translation = "Ya Allah, dengan rahmat dan pertolongan-Mu kami memasuki waktu pagi, dengan-Mu kami memasuki waktu sore, dengan-Mu kami hidup, dengan-Mu kami mati, dan kepada-Mu kami dibangkitkan.",
            targetCount = 1,
            reference = "HR. At-Tirmidzi no. 3391, Abu Dawud no. 5068"
        ),
        DzikirItem(
            id = "pagi_sayyidul_istighfar",
            mode = DzikirMode.PAGI,
            orderIndex = 5,
            title = "Sayyidul Istighfar",
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            transliteration = "Allāhumma anta rabbī lā ilāha illā anta, khalaqtanī wa ana 'abduka, wa ana 'alā 'ahdika wa wa'dika mastaṭa'tu, a'ūżu bika min syarri mā ṣana'tu, abū'u laka bini'matika 'alayya wa abū'u biżanbī fagfir lī fa innahū lā yagfiruż-żunūba illā anta.",
            translation = "Ya Allah, Engkaulah Tuhanku, tiada tuhan selain Engkau. Engkau menciptakanku dan aku adalah hamba-Mu. Aku berada di atas perjanjian dan janji-Mu semampuku. Aku berlindung kepada-Mu dari keburukan yang kuperbuat, aku mengakui nikmat-Mu kepadaku dan mengakui dosaku, maka ampunilah aku; sungguh tiada yang mengampuni dosa selain Engkau.",
            targetCount = 1,
            reference = "HR. Al-Bukhari no. 6306"
        ),
        DzikirItem(
            id = "pagi_bismillah_perlindungan",
            mode = DzikirMode.PAGI,
            orderIndex = 6,
            title = "Mohon Perlindungan dari Mudarat",
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillāhillażī lā yaḍurru ma'asmihī syai'un fil-arḍi wa lā fis-samā'i wa huwas-samī'ul-'alīm.",
            translation = "Dengan nama Allah yang tidak akan membahayakan bersama nama-Nya sesuatu pun di bumi maupun di langit, dan Dialah Yang Maha Mendengar lagi Maha Mengetahui.",
            targetCount = 3,
            reference = "HR. Abu Dawud no. 5088, At-Tirmidzi no. 3388"
        ),
        DzikirItem(
            id = "pagi_radhitu",
            mode = DzikirMode.PAGI,
            orderIndex = 7,
            title = "Ikrar Ridha kepada Allah, Islam & Nabi Muhammad ﷺ",
            arabicText = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            transliteration = "Raḍītu billāhi rabbā, wa bil-islāmi dīnā, wa bi Muḥammadin ṣallallāhu 'alaihi wa sallama nabiyyā.",
            translation = "Aku ridha Allah sebagai Tuhanku, Islam sebagai agamaku, dan Nabi Muhammad ﷺ sebagai nabiku.",
            targetCount = 3,
            reference = "HR. Abu Dawud no. 5072, At-Tirmidzi no. 3389"
        ),
        DzikirItem(
            id = "pagi_hayyu_qayyum",
            mode = DzikirMode.PAGI,
            orderIndex = 8,
            title = "Memohon Pertolongan & Perbaikan Urusan",
            arabicText = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
            transliteration = "Yā ḥayyu yā qayyūmu biraḥmatika astagīṡ, aṣliḥ lī sya'nī kullahū wa lā takilnī ilā nafsī ṭarfata 'ain.",
            translation = "Wahai Yang Maha Hidup lagi terus-menerus mengurus makhluk-Nya, dengan rahmat-Mu aku memohon pertolongan. Perbaikilah seluruh urusanku dan jangan serahkan aku kepada diriku sendiri meski sekejap mata.",
            targetCount = 1,
            reference = "HR. An-Nasa'i ('Amalul Yaum wal Lailah no. 575), Al-Hakim I/545"
        ),
        DzikirItem(
            id = "pagi_tasbih_100",
            mode = DzikirMode.PAGI,
            orderIndex = 9,
            title = "Tasbih Pagi",
            arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            transliteration = "Subḥānallāhi wa biḥamdih",
            translation = "Maha Suci Allah dan segala puji bagi-Nya.",
            targetCount = 100,
            reference = "HR. Muslim no. 2692"
        )
    )

    val eveningDzikir: List<DzikirItem> = listOf(
        DzikirItem(
            id = "petang_ayat_kursi",
            mode = DzikirMode.PETANG,
            orderIndex = 1,
            title = "Ayat Kursi",
            arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            transliteration = "Allāhu lā ilāha illā huwal-ḥayyul-qayyūm, lā ta'khużuhū sinatuw wa lā naum, lahū mā fis-samāwāti wa mā fil-arḍ...",
            translation = "Allah, tidak ada tuhan selain Dia, Yang Maha Hidup lagi terus-menerus mengurus makhluk-Nya. Tidak mengantuk dan tidak tidur...",
            targetCount = 1,
            reference = "QS. Al-Baqarah: 255 • HR. An-Nasa'i ('Amalul Yaum wal Lailah), Al-Hakim I/562"
        ),
        DzikirItem(
            id = "petang_muawwidzat",
            mode = DzikirMode.PETANG,
            orderIndex = 2,
            title = "Surah Al-Ikhlas, Al-Falaq & An-Nas",
            arabicText = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ",
            transliteration = "Qul huwallāhu aḥad. Allāhuṣ-ṣamad. Lam yalid wa lam yūlad. Wa lam yakul lahū kufuwan aḥad. (Dilanjutkan Al-Falaq & An-Nas masing-masing 3x)",
            translation = "Katakanlah (Muhammad): Dialah Allah Yang Maha Esa. Allah tempat meminta segala sesuatu. Dia tidak beranak dan tidak pula diperanakkan. Dan tidak ada sesuatu yang setara dengan Dia.",
            targetCount = 3,
            reference = "QS. Al-Ikhlas, Al-Falaq, An-Nas • HR. Abu Dawud no. 5082, Tirmidzi no. 3575"
        ),
        DzikirItem(
            id = "petang_amsaina",
            mode = DzikirMode.PETANG,
            orderIndex = 3,
            title = "Dzikir Memasuki Waktu Petang",
            arabicText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Amsainā wa amsal-mulku lillāh, wal-ḥamdu lillāh, lā ilāha illallāhu waḥdahū lā syarīka lah, lahul-mulku wa lahul-ḥamdu wa huwa 'alā kulli syai'in qadīr.",
            translation = "Kami telah memasuki waktu petang dan kerajaan hanya milik Allah, segala puji bagi Allah. Tidak ada tuhan yang berhak disembah selain Allah Yang Maha Esa, tiada sekutu bagi-Nya.",
            targetCount = 1,
            reference = "HR. Muslim no. 2723 (Hisnul Muslim)"
        ),
        DzikirItem(
            id = "petang_bika_amsaina",
            mode = DzikirMode.PETANG,
            orderIndex = 4,
            title = "Doa Penyerahan Diri di Sore Hari",
            arabicText = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
            transliteration = "Allāhumma bika amsainā, wa bika aṣbaḥnā, wa bika naḥyā, wa bika namūtu, wa ilaikal-maṣīr.",
            translation = "Ya Allah, dengan rahmat dan pertolongan-Mu kami memasuki waktu petang, dengan-Mu kami memasuki waktu pagi, dengan-Mu kami hidup, dengan-Mu kami mati, dan kepada-Mu tempat kembali.",
            targetCount = 1,
            reference = "HR. At-Tirmidzi no. 3391, Abu Dawud no. 5068"
        ),
        DzikirItem(
            id = "petang_sayyidul_istighfar",
            mode = DzikirMode.PETANG,
            orderIndex = 5,
            title = "Sayyidul Istighfar",
            arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            transliteration = "Allāhumma anta rabbī lā ilāha illā anta, khalaqtanī wa ana 'abduka, wa ana 'alā 'ahdika wa wa'dika mastaṭa'tu, a'ūżu bika min syarri mā ṣana'tu, abū'u laka bini'matika 'alayya wa abū'u biżanbī fagfir lī fa innahū lā yagfiruż-żunūba illā anta.",
            translation = "Ya Allah, Engkaulah Tuhanku, tiada tuhan selain Engkau. Engkau menciptakanku dan aku adalah hamba-Mu. Aku mengakui nikmat-Mu kepadaku dan mengakui dosaku, maka ampunilah aku.",
            targetCount = 1,
            reference = "HR. Al-Bukhari no. 6306"
        ),
        DzikirItem(
            id = "petang_kalimat_tammah",
            mode = DzikirMode.PETANG,
            orderIndex = 6,
            title = "Mohon Perlindungan di Malam Hari",
            arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A'ūżu bikalimātillāhit-tāmmāti min syarri mā khalaq.",
            translation = "Aku berlindung dengan kalimat-kalimat Allah yang sempurna dari kejahatan makhluk yang Dia ciptakan.",
            targetCount = 3,
            reference = "HR. Muslim no. 2708 & 2709"
        ),
        DzikirItem(
            id = "petang_bismillah_perlindungan",
            mode = DzikirMode.PETANG,
            orderIndex = 7,
            title = "Mohon Perlindungan dari Mudarat",
            arabicText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillāhillażī lā yaḍurru ma'asmihī syai'un fil-arḍi wa lā fis-samā'i wa huwas-samī'ul-'alīm.",
            translation = "Dengan nama Allah yang tidak akan membahayakan bersama nama-Nya sesuatu pun di bumi maupun di langit, dan Dialah Yang Maha Mendengar lagi Maha Mengetahui.",
            targetCount = 3,
            reference = "HR. Abu Dawud no. 5088, At-Tirmidzi no. 3388"
        ),
        DzikirItem(
            id = "petang_tasbih_100",
            mode = DzikirMode.PETANG,
            orderIndex = 8,
            title = "Tasbih Petang",
            arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            transliteration = "Subḥānallāhi wa biḥamdih",
            translation = "Maha Suci Allah dan segala puji bagi-Nya.",
            targetCount = 100,
            reference = "HR. Muslim no. 2692"
        )
    )

    val afterPrayerDzikir: List<DzikirItem> = listOf(
        DzikirItem(
            id = "salat_istighfar",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 1,
            title = "Istighfar Setelah Salam",
            arabicText = "أَسْتَغْفِرُ اللَّهَ",
            transliteration = "Astaghfirullāh (3x)",
            translation = "Aku memohon ampun kepada Allah.",
            targetCount = 3,
            reference = "HR. Muslim no. 591"
        ),
        DzikirItem(
            id = "salat_antassalam",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 2,
            title = "Allahumma Antas-Salam",
            arabicText = "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            transliteration = "Allāhumma antas-salāmu wa minkas-salām, tabārakta yā żal-jalāli wal-ikrām.",
            translation = "Ya Allah, Engkaulah Yang Maha Sejahtera dan dari-Mu lah kesejahteraan; Maha Berkah Engkau wahai Pemilik keagungan dan kemuliaan.",
            targetCount = 1,
            reference = "HR. Muslim no. 591"
        ),
        DzikirItem(
            id = "salat_tahlil_bukhari",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 3,
            title = "Tahlil & Pujian Kepada Allah",
            arabicText = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ",
            transliteration = "Lā ilāha illallāhu waḥdahū lā syarīka lah, lahul-mulku wa lahul-ḥamdu wa huwa 'alā kulli syai'in qadīr. Allāhumma lā māni'a limā a'ṭaita wa lā mu'ṭiya limā mana'ta wa lā yanfa'u żal-jaddi minkal-jadd.",
            translation = "Tiada tuhan selain Allah Yang Maha Esa, tiada sekutu bagi-Nya. Milik-Nya kerajaan dan pujian, dan Dia Mahakuasa atas segala sesuatu. Ya Allah, tiada yang dapat menghalangi apa yang Engkau beri, tiada yang dapat memberi apa yang Engkau halangi, dan tidak berguna kekayaan seseorang di hadapan siksa-Mu.",
            targetCount = 1,
            reference = "HR. Al-Bukhari no. 844, Muslim no. 593"
        ),
        DzikirItem(
            id = "salat_subhanallah",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 4,
            title = "Tasbih (33x)",
            arabicText = "سُبْحَانَ اللَّهِ",
            transliteration = "Subḥānallāh",
            translation = "Maha Suci Allah",
            targetCount = 33,
            reference = "HR. Muslim no. 597",
            sourceNote = "Bagian dari rangkaian tasbih 33x, tahmid 33x, takbir 33x sesuai riwayat HR. Muslim no. 597."
        ),
        DzikirItem(
            id = "salat_alhamdulillah",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 5,
            title = "Tahmid (33x)",
            arabicText = "الْحَمْدُ لِلَّهِ",
            transliteration = "Al-ḥamdu lillāh",
            translation = "Segala puji bagi Allah",
            targetCount = 33,
            reference = "HR. Muslim no. 597"
        ),
        DzikirItem(
            id = "salat_allahu_akbar",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 6,
            title = "Takbir (33x)",
            arabicText = "اللَّهُ أَكْبَرُ",
            transliteration = "Allāhu akbar",
            translation = "Allah Maha Besar",
            targetCount = 33,
            reference = "HR. Muslim no. 597",
            sourceNote = "Dalam riwayat lain (HR. Muslim no. 596), Takbir dapat dibaca 34x tanpa tahlil penutup."
        ),
        DzikirItem(
            id = "salat_penutup_100",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 7,
            title = "Tahlil Penggenap ke-100",
            arabicText = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Lā ilāha illallāhu waḥdahū lā syarīka lah, lahul-mulku wa lahul-ḥamdu wa huwa 'alā kulli syai'in qadīr.",
            translation = "Tiada tuhan selain Allah Yang Maha Esa, tiada sekutu bagi-Nya. Milik-Nya kerajaan dan pujian, dan Dia Mahakuasa atas segala sesuatu.",
            targetCount = 1,
            reference = "HR. Muslim no. 597",
            sourceNote = "Penggenap bilangan 99 menjadi 100 sesuai lafaz HR. Muslim no. 597."
        ),
        DzikirItem(
            id = "salat_ayat_kursi",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 8,
            title = "Membaca Ayat Kursi",
            arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            transliteration = "Allāhu lā ilāha illā huwal-ḥayyul-qayyūm...",
            translation = "Allah, tidak ada tuhan selain Dia, Yang Maha Hidup lagi terus-menerus mengurus makhluk-Nya...",
            targetCount = 1,
            reference = "QS. Al-Baqarah: 255 • HR. An-Nasa'i dalam 'Amalul Yaum wal Lailah no. 100"
        ),
        DzikirItem(
            id = "salat_ainni",
            mode = DzikirMode.SETELAH_SALAT,
            orderIndex = 9,
            title = "Doa Pertolongan dalam Dzikir & Ibadah",
            arabicText = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ",
            transliteration = "Allāhumma a'innī 'alā żikrika wa syukrika wa ḥusni 'ibādatik.",
            translation = "Ya Allah, tolonglah aku agar selalu berdzikir kepada-Mu, bersyukur kepada-Mu, dan beribadah dengan baik kepada-Mu.",
            targetCount = 1,
            reference = "HR. Abu Dawud no. 1522, An-Nasa'i no. 1303"
        )
    )

    fun dzikirByMode(mode: DzikirMode): List<DzikirItem> = when (mode) {
        DzikirMode.PAGI -> morningDzikir
        DzikirMode.PETANG -> eveningDzikir
        DzikirMode.SETELAH_SALAT -> afterPrayerDzikir
    }

    val dailyDoas: List<DoaItem> = listOf(
        DoaItem(
            id = "doa_bangun_tidur",
            category = DoaCategory.BANGUN_TIDUR,
            title = "Doa Bangun Tidur",
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            transliteration = "Al-ḥamdu lillāhillażī aḥyānā ba'da mā amātanā wa ilaihin-nusyūr.",
            translation = "Segala puji bagi Allah yang telah menghidupkan kami setelah Dia mematikan (menidurkan) kami, dan hanya kepada-Nya kami akan dibangkitkan.",
            reference = "HR. Al-Bukhari no. 6312",
            isFeatured = true
        ),
        DoaItem(
            id = "doa_sebelum_tidur",
            category = DoaCategory.SEBELUM_TIDUR,
            title = "Doa Sebelum Tidur",
            arabicText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            transliteration = "Bismikallāhumma amūtu wa aḥyā.",
            translation = "Dengan menyebut nama-Mu ya Allah, aku mati dan aku hidup.",
            reference = "HR. Al-Bukhari no. 6324"
        ),
        DoaItem(
            id = "doa_masuk_kamar_mandi",
            category = DoaCategory.MASUK_KAMAR_MANDI,
            title = "Doa Masuk Kamar Mandi",
            arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ",
            transliteration = "Allāhumma innī a'ūżu bika minal-khubuṡi wal-khabā'iṡ.",
            translation = "Ya Allah, sesungguhnya aku berlindung kepada-Mu dari godaan setan laki-laki dan setan perempuan.",
            reference = "HR. Al-Bukhari no. 142, Muslim no. 375"
        ),
        DoaItem(
            id = "doa_keluar_kamar_mandi",
            category = DoaCategory.KELUAR_KAMAR_MANDI,
            title = "Doa Keluar Kamar Mandi",
            arabicText = "غُفْرَانَكَ",
            transliteration = "Ghufrānaka.",
            translation = "Aku memohon ampunan-Mu (ya Allah).",
            reference = "HR. Abu Dawud no. 30, At-Tirmidzi no. 7"
        ),
        DoaItem(
            id = "doa_sebelum_makan",
            category = DoaCategory.SEBELUM_MAKAN,
            title = "Doa Sebelum Makan",
            arabicText = "بِسْمِ اللَّهِ",
            transliteration = "Bismillāh.",
            translation = "Dengan menyebut nama Allah.",
            reference = "HR. Al-Bukhari no. 5376, Muslim no. 2022",
            notes = "Jika lupa membaca di awal, dianjurkan membaca: Bismillāhi fī awwalihī wa ākhirih (HR. Abu Dawud no. 3767)."
        ),
        DoaItem(
            id = "doa_sesudah_makan",
            category = DoaCategory.SESUDAH_MAKAN,
            title = "Doa Sesudah Makan",
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
            transliteration = "Al-ḥamdu lillāhillażī aṭ'amanī hāżā wa razaqanīhi min gairi ḥaulin minnī wa lā quwwah.",
            translation = "Segala puji bagi Allah yang telah memberiku makan makanan ini dan mengaruniakannya kepadaku tanpa daya dan kekuatan dariku.",
            reference = "HR. Abu Dawud no. 4023, At-Tirmidzi no. 3458"
        ),
        DoaItem(
            id = "doa_masuk_rumah",
            category = DoaCategory.MASUK_RUMAH,
            title = "Doa Masuk Rumah",
            arabicText = "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا",
            transliteration = "Bismillāhi walajnā, wa bismillāhi kharajnā, wa 'alallāhi rabbinā tawakkalnā.",
            translation = "Dengan nama Allah kami masuk, dengan nama Allah kami keluar, dan kepada Allah Tuhan kami, kami bertawakal.",
            reference = "HR. Abu Dawud no. 5096 (Hisnul Muslim)",
            notes = "Dianjurkan pula mengucapkan salam kepada penghuni rumah (QS. An-Nur: 61)."
        ),
        DoaItem(
            id = "doa_keluar_rumah",
            category = DoaCategory.KELUAR_RUMAH,
            title = "Doa Keluar Rumah",
            arabicText = "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            transliteration = "Bismillāhi tawakkaltu 'alallāh, lā ḥaula wa lā quwwata illā billāh.",
            translation = "Dengan nama Allah, aku bertawakal kepada Allah. Tiada daya dan kekuatan kecuali dengan pertolongan Allah.",
            reference = "HR. Abu Dawud no. 5095, At-Tirmidzi no. 3426",
            isFeatured = true
        ),
        DoaItem(
            id = "doa_bepergian",
            category = DoaCategory.BEPERGIAN,
            title = "Doa Bepergian (Safar)",
            arabicText = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ",
            transliteration = "Subḥānallażī sakhkhara lanā hāżā wa mā kunnā lahū muqrinīn, wa innā ilā rabbinā lamunqalibūn.",
            translation = "Maha Suci Allah yang telah menundukkan kendaraan ini bagi kami, padahal kami sebelumnya tidak mampu menguasainya. Dan sesungguhnya kami akan kembali kepada Tuhan kami.",
            reference = "QS. Az-Zukhruf: 13–14 • HR. Muslim no. 1342"
        ),
        DoaItem(
            id = "doa_orang_tua",
            category = DoaCategory.ORANG_TUA,
            title = "Doa untuk Kedua Orang Tua",
            arabicText = "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
            transliteration = "Rabbir-ḥamhumā kamā rabbayānī ṣaghīrā.",
            translation = "Ya Tuhanku, sayangilah keduanya sebagaimana mereka berdua telah mendidik aku di waktu kecil.",
            reference = "QS. Al-Isra: 24",
            isFeatured = true
        ),
        DoaItem(
            id = "doa_perlindungan",
            category = DoaCategory.PERLINDUNGAN,
            title = "Doa Memohon Perlindungan",
            arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A'ūżu bikalimātillāhit-tāmmāti min syarri mā khalaq.",
            translation = "Aku berlindung dengan kalimat-kalimat Allah yang sempurna dari kejahatan makhluk yang Dia ciptakan.",
            reference = "HR. Muslim no. 2708"
        ),
        DoaItem(
            id = "doa_ampunan",
            category = DoaCategory.AMPUNAN,
            title = "Doa Memohon Ampunan & Tobat",
            arabicText = "رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ",
            transliteration = "Rabbigfir lī wa tub 'alayya innaka antat-tawwābur-raḥīm.",
            translation = "Ya Tuhanku, ampunilah aku dan terimalah tobatku, sesungguhnya Engkau Maha Penerima tobat lagi Maha Penyayang.",
            reference = "HR. Abu Dawud no. 1516, At-Tirmidzi no. 3434"
        ),
        DoaItem(
            id = "doa_sedih",
            category = DoaCategory.KETIKA_SEDIH,
            title = "Doa Ketika Sedih & Gelisah",
            arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",
            transliteration = "Allāhumma innī a'ūżu bika minal-hammi wal-ḥazan, wal-'ajzi wal-kasal, wal-bukhli wal-jubn, wa ḍala'id-daini wa ghalabatir-rijāl.",
            translation = "Ya Allah, aku berlindung kepada-Mu dari rasa gelisah dan kesedihan, dari kelemahan dan kemalasan, dari sifat kikir dan pengecut, serta dari lilitan utang dan penindasan orang lain.",
            reference = "HR. Al-Bukhari no. 6369",
            isFeatured = true
        ),
        DoaItem(
            id = "doa_sakit",
            category = DoaCategory.KETIKA_SAKIT,
            title = "Doa Ketika Sakit",
            arabicText = "أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ",
            transliteration = "A'ūżu billāhi wa qudratihī min syarri mā ajidu wa uḥāżir.",
            translation = "Aku berlindung kepada Allah dan kekuasaan-Nya dari keburukan rasa sakit yang aku rasakan dan aku khawatirkan.",
            reference = "HR. Muslim no. 2202",
            notes = "Dianjurkan membaca 'Bismillāh' 3x lalu doa ini 7x sambil meletakkan tangan pada bagian tubuh yang sakit sesuai HR. Muslim no. 2202."
        ),
        DoaItem(
            id = "doa_belajar",
            category = DoaCategory.BELAJAR,
            title = "Doa Belajar & Ilmu Bermanfaat",
            arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا",
            transliteration = "Allāhumma innī as'aluka 'ilman nāfi'ā, wa rizqan ṭayyibā, wa 'amalan mutaqabbalā.",
            translation = "Ya Allah, sesungguhnya aku memohon kepada-Mu ilmu yang bermanfaat, rezeki yang baik (halal), dan amal yang diterima.",
            reference = "HR. Ibnu Majah no. 925",
            notes = "Dapat diawali atau disandingkan dengan doa Al-Qur'an: Rabbi zidnī 'ilmā (QS. Taha: 114).",
            isFeatured = true
        ),
        DoaItem(
            id = "doa_rezeki",
            category = DoaCategory.MEMOHON_REZEKI,
            title = "Doa Memohon Rezeki Halal",
            arabicText = "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ",
            transliteration = "Allāhummakfinī biḥalālika 'an ḥarāmik, wa agninī bifaḍlika 'amman siwāk.",
            translation = "Ya Allah, cukupkanlah aku dengan rezeki halal-Mu agar terhindar dari yang haram, dan kayakanlah aku dengan karunia-Mu agar tidak bergantung kepada selain-Mu.",
            reference = "HR. At-Tirmidzi no. 3563"
        ),
        DoaItem(
            id = "doa_setelah_salat",
            category = DoaCategory.SETELAH_SALAT,
            title = "Doa Kebaikan Dunia & Akhirat",
            arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            transliteration = "Rabbanā ātinā fid-dunyā ḥasanatan wa fil-ākhirati ḥasanatan wa qinā 'ażāban-nār.",
            translation = "Ya Tuhan kami, berilah kami kebaikan di dunia dan kebaikan di akhirat, serta peliharalah kami dari azab neraka.",
            reference = "QS. Al-Baqarah: 201 • HR. Al-Bukhari no. 6389",
            isFeatured = true
        ),
        DoaItem(
            id = "doa_pilihan_keteguhan_hati",
            category = DoaCategory.AMPUNAN,
            title = "Doa Memohon Keteguhan Hati",
            arabicText = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
            transliteration = "Yā muqallibal-qulūbi ṡabbit qalbī 'alā dīnik.",
            translation = "Wahai Dzat yang membolak-balikkan hati, teguhkanlah hatiku di atas agama-Mu.",
            reference = "HR. At-Tirmidzi no. 2140",
            isFeatured = true
        ),
        DoaItem(
            id = "doa_pilihan_kelancaran_urusan",
            category = DoaCategory.BELAJAR,
            title = "Doa Kelancaran Lisan & Urusan (Nabi Musa)",
            arabicText = "رَبِّ اشْرَحْ لِي صَدْرِي ۝ وَيَسِّرْ لِي أَمْرِي ۝ وَاحْلُلْ عُقْدَةً مِنْ لِسَانِي ۝ يَفْقَهُوا قَوْلِي",
            transliteration = "Rabbisy-raḥ lī ṣadrī, wa yassir lī amrī, waḥlul 'uqdatam mil-lisānī, yafqahū qaulī.",
            translation = "Ya Tuhanku, lapangkanlah dadaku, mudahkanlah urusanku, dan lepaskanlah kekakuan dari lidahku agar mereka mengerti perkataanku.",
            reference = "QS. Taha: 25–28",
            isFeatured = true
        )
    )

    fun getDoaById(id: String): DoaItem? =
        dailyDoas.firstOrNull { it.id == id }
}
