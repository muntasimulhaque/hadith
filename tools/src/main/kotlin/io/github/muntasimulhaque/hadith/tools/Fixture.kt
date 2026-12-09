package io.github.muntasimulhaque.hadith.tools

/**
 * The small fixture: enough shapes to build the app and run every gate before
 * the full content arrives. Its words are real (Bukhari 1 and Muslim 8), so a
 * test that reads them reads the app's own page.
 */
object Fixture {

    fun read(): ContentSet {
        val collections = listOf(
            SourceCollection("bukhari", "Sahih al-Bukhari", "صحيح البخاري", "Muhsin Khan"),
            SourceCollection("muslim", "Sahih Muslim", "صحيح مسلم", "Abdul Hamid Siddiqui"),
        )
        val books = listOf(
            SourceBook("bukhari", 1, "Revelation", "الوحي"),
            SourceBook("bukhari", 2, "Belief", "الإيمان"),
            SourceBook("muslim", 0, "Introduction", "المقدمة"),
            SourceBook("muslim", 1, "The Book of Faith", "كتاب الإيمان"),
        )
        val chapters = listOf(
            SourceChapter("bukhari", 1, "b1-1", 1, "How the Divine Revelation started", "باب كَيْفَ كَانَ بَدْءُ الْوَحْىِ"),
            SourceChapter("bukhari", 2, "b2-1", 1, "Belief", "باب الإيمان"),
            SourceChapter("muslim", 1, "m1-1", 1, "Explaining Al-Iman, Al-Islam, and Al-Ihsan", "باب بيان الإيمان والإسلام والإحسان"),
        )
        val hadiths = listOf(
            SourceHadith(
                "bukhari", "1", 0, 1, "b1-1",
                "حَدَّثَنَا الْحُمَيْدِيُّ عَبْدُ اللَّهِ بْنُ الزُّبَيْرِ، قَالَ: حَدَّثَنَا سُفْيَانُ، قَالَ: " +
                    "حَدَّثَنَا يَحْيَى بْنُ سَعِيدٍ الْأَنْصَارِيُّ، قَالَ: أَخْبَرَنِي مُحَمَّدُ بْنُ إِبْرَاهِيمَ التَّيْمِيُّ، " +
                    "أَنَّهُ سَمِعَ عَلْقَمَةَ بْنَ وَقَّاصٍ اللَّيْثِيَّ، يَقُولُ: سَمِعْتُ عُمَرَ بْنَ الْخَطَّابِ رَضِيَ اللَّهُ " +
                    "عَنْهُ عَلَى الْمِنْبَرِ، قَالَ: سَمِعْتُ رَسُولَ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ يَقُولُ: " +
                    "إِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
                "Narrated 'Umar bin Al-Khattab: I heard Allah's Messenger (ﷺ) saying, The reward of deeds depends " +
                    "upon the intentions and every person will get the reward according to what he has intended.",
                "Sahih", "صحيح", null,
            ),
            SourceHadith(
                "bukhari", "2", 1, 1, "b1-1",
                "حَدَّثَنَا عَبْدُ اللَّهِ بْنُ يُوسُفَ، قَالَ: أَخْبَرَنَا مَالِكٌ، عَنْ هِشَامِ بْنِ عُرْوَةَ، " +
                    "عَنْ أَبِيهِ، عَنْ عَائِشَةَ أُمِّ الْمُؤْمِنِينَ رَضِيَ اللَّهُ عَنْهَا أَنَّ الْحَارِثَ بْنَ هِشَامٍ " +
                    "سَأَلَ رَسُولَ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ: كَيْفَ يَأْتِيكَ الْوَحْيُ؟",
                "Narrated 'Aisha: (the mother of the faithful believers) Al-Harith bin Hisham asked Allah's " +
                    "Messenger (ﷺ) how the Divine Inspiration was revealed to him.",
                "Sahih", "صحيح", null,
            ),
            SourceHadith(
                "bukhari", "3", 2, 1, "b1-1",
                "حَدَّثَنَا يَحْيَى بْنُ بُكَيْرٍ، قَالَ: حَدَّثَنَا اللَّيْثُ، عَنْ عُقَيْلٍ، عَنِ ابْنِ شِهَابٍ، " +
                    "أَنَّ عُرْوَةَ بْنَ الزُّبَيْرِ حَدَّثَهُ أَنَّ عَائِشَةَ رَضِيَ اللَّهُ عَنْهَا قَالَتْ: أَوَّلُ مَا بُدِئَ " +
                    "بِهِ رَسُولُ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ الرُّؤْيَا الصَّالِحَةُ فِي النَّوْمِ",
                "Narrated 'Aisha: The commencement of the Divine Inspiration to Allah's Messenger (ﷺ) was in the " +
                    "form of good dreams which came true like bright daylight.",
                "Sahih", "صحيح", null,
            ),
            SourceHadith(
                "bukhari", "8", 0, 2, "b2-1",
                "حَدَّثَنَا عُبَيْدُ اللَّهِ، عَنْ سَالِمٍ، عَنِ ابْنِ عُمَرَ رَضِيَ اللَّهُ عَنْهُمَا أَنَّ رَسُولَ اللَّهِ " +
                    "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ قَالَ: بُنِيَ الْإِسْلَامُ عَلَى خَمْسٍ",
                "Narrated Ibn 'Umar: Allah's Messenger (ﷺ) said: Islam is based on the following five principles: " +
                    "to testify that none has the right to be worshipped but Allah, to offer the prayers, to pay " +
                    "Zakat, to perform Hajj, and to observe fast during the month of Ramadan.",
                "Sahih", "صحيح", null,
            ),
            SourceHadith(
                "muslim", "8a", 0, 1, "m1-1",
                "حَدَّثَنِي أَبُو خَيْثَمَةَ، زُهَيْرُ بْنُ حَرْبٍ، عَنْ يَحْيَى بْنِ يَعْمَرَ، قَالَ: كَانَ أَوَّلُ مَنْ " +
                    "قَالَ فِي الْقَدَرِ بِالْبَصْرَةِ مَعْبَدٌ الْجُهَنِيُّ",
                "It is narrated on the authority of Yahya b. Ya'mur that the first man who discussed Qadar " +
                    "(divine decree) in Basra was Ma'bad al-Juhani.",
                "Sahih", "صحيح", null,
            ),
            SourceHadith(
                "muslim", "8b", 1, 1, "m1-1",
                "حَدَّثَنِي مُحَمَّدُ بْنُ عَبْدِ اللَّهِ بْنِ قُهْزَاذَ، عَنْ عَبْدِ اللَّهِ بْنِ عُمَرَ قَالَ: " +
                    "بَيْنَمَا نَحْنُ جُلُوسٌ عِنْدَ رَسُولِ اللَّهِ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ إِذْ جَاءَ رَجُلٌ",
                "It is narrated on the authority of 'Abdullah b. 'Umar that his father said: We were sitting with " +
                    "the Messenger of Allah (ﷺ) one day when a man came to us.",
                "Sahih", "صحيح", null,
            ),
        )
        return ContentSet("fixture", collections, books, chapters, hadiths)
    }
}
