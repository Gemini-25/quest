package io.github.gemini25.questlog.designsystem.sprite

// 12 × 12 아이콘 38장. 네 귀퉁이는 비우고(휘장 틀과 겹치지 않게), 빛은 왼쪽 위에서 온다.
internal val iconSprites: Map<String, PixelSprite> = mapOf(
    "tab_board" to pixelSprite(
        12, 12,
        """
        ............
        .KKKKKKKKKK.
        K1111111111K
        K11WWKWWW12K
        K11WWWWWW12K
        K11WKKKKW12K
        K11WWWWWW12K
        K11WKKKWW12K
        K11WWWWWW12K
        K2222222222K
        .KKKKKKKKKK.
        ..KK....KK..
        """,
    ),
    "tab_quests" to pixelSprite(
        12, 12,
        """
        ............
        .KKKKKKKKKK.
        KW111111112K
        .KKKKKKKKKK.
        ..K111111K..
        ..K1KKKK1K..
        ..K111111K..
        ..K1KKK12K..
        ..K111122K..
        .KKKKKKKKKK.
        KW111111112K
        .KKKKKKKKKK.
        """,
    ),
    "tab_character" to pixelSprite(
        12, 12,
        """
        ............
        ....KKKK....
        ...K1111K...
        ..K1W1111K..
        ..K1W1111K..
        ..K111112K..
        ...K1112K...
        ....KKKK....
        ..KK1112KK..
        .K11111112K.
        K1111111112K
        .KKKKKKKKKK.
        """,
    ),
    "tab_records" to pixelSprite(
        12, 12,
        """
        ............
        ....KKKK....
        ....KW1K....
        ....K11K....
        ....K11KKKK.
        ....K11KW1K.
        .KKKK11K11K.
        .KW1K11K11K.
        .K11K12K12K.
        .K12K12K12K.
        .KKKKKKKKKK.
        ............
        """,
    ),
    "type_daily" to pixelSprite(
        12, 12,
        """
        .....KK.....
        ..K.KYYK.K..
        .KYKKYYKKyK.
        ..K.KKKK.K..
        .KKKWYYYKKK.
        KYYKYYYYKYyK
        KYYKYYYyKyyK
        .KKKYYyyKKK.
        ..K.KKKK.K..
        .KYKKyyKKyK.
        ..K.KyyK.K..
        .....KK.....
        """,
    ),
    "type_weekly" to pixelSprite(
        12, 12,
        """
        ............
        ...K....K...
        .KKKKKKKKKK.
        KRRKRRRRKRrK
        KRRRRRRRRRrK
        KKKKKKKKKKKK
        KPPPPPPPPPqK
        KPKPKPKPKPqK
        KPPPPPPPPPqK
        KPKPKPKPPPqK
        KqqqqqqqqqqK
        .KKKKKKKKKK.
        """,
    ),
    "type_once" to pixelSprite(
        12, 12,
        """
        ............
        .KKKKKKKKK..
        KPPPPPPPPpK.
        KpppppppppK.
        .KPPPPPPPK..
        .KPKKKKPPK..
        .KPPPPPPPK..
        .KPKKKPPPK..
        .KPPPPPPpKK.
        .KPPPPPpKPpK
        .KKKKKKKKppK
        .........KK.
        """,
    ),
    "type_main" to pixelSprite(
        12, 12,
        """
        ............
        ..KK........
        .KnKKKKK....
        .KnKRRRRKK..
        .KnKRRRRRRK.
        .KnKRRRRrK..
        .KnKRRrrK...
        .KnKKKKK....
        .KnK........
        .KnK........
        .KnK........
        ..KK........
        """,
    ),
    "stat_heart" to pixelSprite(
        12, 12,
        """
        ............
        ..KK....KK..
        .K11K..K11K.
        K1W111K1111K
        K1W11111111K
        K1111111112K
        .K11111112K.
        ..K111112K..
        ...K1112K...
        ....K12K....
        .....KK.....
        ............
        """,
    ),
    "stat_book" to pixelSprite(
        12, 12,
        """
        ............
        .KKK....KKK.
        K1WWKK.KWW2K
        K1WWWWKWWW2K
        K1WwwWKwwW2K
        K1WWWWKWWW2K
        K1WwwWKwwW2K
        K1WWWWKWWW2K
        K1KKWWKWKK2K
        K111KKKK222K
        .KKK....KKK.
        ............
        """,
    ),
    "stat_target" to pixelSprite(
        12, 12,
        """
        ....KKKK....
        ..KK1111KK..
        .K11WWWW11K.
        .K1W1111W1K.
        K1W11WW11W1K
        K1W1WKKW1W2K
        K1W1WKKW1W2K
        K1W11WW11W2K
        .K1W1111W2K.
        .K12WWWW22K.
        ..KK2222KK..
        ....KKKK....
        """,
    ),
    "stat_house" to pixelSprite(
        12, 12,
        """
        .....KK.....
        ....KW1K....
        ...KW111K...
        ..KW11112K..
        .KW1111122K.
        KKKKKKKKKKKK
        .KWWWWWWWwK.
        .KWWKKKKWwK.
        .KWWK22KWwK.
        .KWWK22KWwK.
        .KKKKKKKKKK.
        ............
        """,
    ),
    "stat_moon" to pixelSprite(
        12, 12,
        """
        ...KKKK.....
        ..K11K......
        .K1WK.......
        .K1WK.......
        K1W1K.......
        K1W1K.......
        K1W11K......
        K1111K......
        .K1112KK....
        .K111222KKK.
        ..KK22222K..
        ....KKKKK...
        """,
    ),
    "stat_letter" to pixelSprite(
        12, 12,
        """
        ............
        ............
        .KKKKKKKKKK.
        KK11111111KK
        K1K111111K2K
        K11K1111K12K
        K1W1KKKK112K
        K1111111112K
        K1111111112K
        K2222222222K
        .KKKKKKKKKK.
        ............
        """,
    ),
    "stat_sword" to pixelSprite(
        12, 12,
        """
        .........KK.
        ........KWWK
        .......KWWwK
        ......KWWwK.
        .....KWWwK..
        ..KKKWWwK...
        ..K1KWwK....
        ...K1KKKK...
        ..K2K1112K..
        .K2K.KKKK...
        K11K........
        .KK.........
        """,
    ),
    "stat_shield" to pixelSprite(
        12, 12,
        """
        ............
        .KKKKKKKKKK.
        K1W11122222K
        K1W11122222K
        K1W11122222K
        K1111122222K
        K1111122222K
        .K11112222K.
        ..K111222K..
        ...K1122K...
        ....K12K....
        .....KK.....
        """,
    ),
    "stat_star" to pixelSprite(
        12, 12,
        """
        .....KK.....
        ....K11K....
        ....KW1K....
        ...KW112K...
        KKKK1111KKKK
        K1W11111112K
        .K11111112K.
        ..K111112K..
        ..K11KK12K..
        .K12K..K12K.
        .KKK....KKK.
        ............
        """,
    ),
    "stat_note" to pixelSprite(
        12, 12,
        """
        .....KKKK...
        .....K111K..
        .....K1K11K.
        .....K1KK12K
        .....K1K.K2K
        .....K1K.KK.
        .....K1K....
        ..KKKK1K....
        .K1W1111K...
        K1W111112K..
        K1111122K...
        .KKKKKKK....
        """,
    ),
    "stat_brush" to pixelSprite(
        12, 12,
        """
        ..........K.
        .........KnK
        ........KnnK
        .......KnnK.
        ......KnnK..
        .....KSSK...
        ...KKSSK....
        ..K111K.....
        .K11112K....
        .K11122K....
        K1222KK.....
        .KKKK.......
        """,
    ),
    "stat_coin" to pixelSprite(
        12, 12,
        """
        ............
        ..KKKKKKKK..
        .K1W111112K.
        K1W11KK1112K
        K1W11K21112K
        K1111K21112K
        K1111K21122K
        K1111K21122K
        K2111111222K
        .K22222222K.
        ..KKKKKKKK..
        ............
        """,
    ),
    "stat_leaf" to pixelSprite(
        12, 12,
        """
        .......KKKK.
        .KKK..K1112K
        K1W1K.K1112K
        K1111KK112K.
        .K1112K12K..
        ..KK11K2K...
        ....KK2K....
        ....K12K....
        ...KK12KK...
        ..KNNNNNNK..
        .KNNNNNNNNK.
        ..KKKKKKKK..
        """,
    ),
    "stat_potion" to pixelSprite(
        12, 12,
        """
        ....KKKK....
        ....KnnK....
        ....KWWK....
        ...KKWWKK...
        ..K111111K..
        .K1W111111K.
        K1W11111112K
        K1111111112K
        K1111111122K
        .K11111122K.
        ..K222222K..
        ...KKKKKK...
        """,
    ),
    "stat_boot" to pixelSprite(
        12, 12,
        """
        ............
        ..KKKKKK....
        ..KWWWWK....
        ..KKKKKK....
        ..KW112K....
        ..K1112K....
        ..K1112K....
        ..K11112KK..
        ..K1111112K.
        .KK1111122K.
        .KmmKKKKKKK.
        .KKK........
        """,
    ),
    "stat_gem" to pixelSprite(
        12, 12,
        """
        ............
        ...KKKKKK...
        ..KWW1112K..
        .KWW111122K.
        KKKKKKKKKKKK
        K1W11111222K
        .K1W111122K.
        ..K111122K..
        ...K1122K...
        ....K12K....
        .....KK.....
        ............
        """,
    ),
    "ach_stamp" to pixelSprite(
        12, 12,
        """
        ....KKKK....
        ...KnnnNK...
        ...KnnNNK...
        ....KnNK....
        ....KnNK....
        ...KKnNKK...
        ..KnnnnNNK..
        .KnnnnnnNNK.
        .KKKKKKKKKK.
        .KRRRRRRRrK.
        .KrrrrrrrrK.
        ..KKKKKKKK..
        """,
    ),
    "ach_flame" to pixelSprite(
        12, 12,
        """
        .....K......
        ....KOK.....
        ....KOOK....
        ...KOOOK.K..
        ...KOYOOKOK.
        ..KOOYOOOOK.
        ..KOYYYOOOK.
        .KOOYWYYOoK.
        .KOYYWWYOoK.
        .KOOYWWYOoK.
        ..KOOYYOoK..
        ...KKKKKK...
        """,
    ),
    "ach_calendar" to pixelSprite(
        12, 12,
        """
        ............
        ..K......K..
        .KKKKKKKKKK.
        KqKqqqqqqKqK
        KKKKKKKKKKKK
        KPPPPPPPKKPK
        KPPPPPPKEEKK
        KPKKPPKEEKPK
        KKEEKKEEKPPK
        KPKEEEEKPPqK
        KqqKeeKqqqqK
        .KKKKKKKKKK.
        """,
    ),
    "ach_crown" to pixelSprite(
        12, 12,
        """
        ............
        ............
        .K...KK...K.
        KYK.KYYK.KyK
        KYYKYWYYKYyK
        KYYYYYYYYYyK
        KKKKKKKKKKKK
        KYRYYRRYYRyK
        KyyyyyyyyyyK
        .KKKKKKKKKK.
        ............
        ............
        """,
    ),
    "ach_sun" to pixelSprite(
        12, 12,
        """
        .....KK.....
        ....KYYK....
        .KK..KK..KK.
        KYyK....KYyK
        .KK.KKKK.KK.
        ...KWYYYK...
        ..KWYYYYyK..
        .KYYYYYYyyK.
        KKKKKKKKKKKK
        KOOOOOOOOOOK
        .KKKKKKKKKK.
        ............
        """,
    ),
    "ui_check" to pixelSprite(
        12, 12,
        """
        ............
        ..........K.
        .........K1K
        ........K11K
        .KK....K11K.
        K11K..K11K..
        K111KK11K...
        .K11111K....
        ..K112K.....
        ...K2K......
        ....K.......
        ............
        """,
    ),
    "ui_plus" to pixelSprite(
        12, 12,
        """
        ............
        ....KKKK....
        ....KW1K....
        ....K11K....
        .KKKK11KKKK.
        .KW1111112K.
        .K11111122K.
        .KKKK12KKKK.
        ....K12K....
        ....K22K....
        ....KKKK....
        ............
        """,
    ),
    "ui_close" to pixelSprite(
        12, 12,
        """
        ............
        .KK......KK.
        KW1K....K11K
        K111K..K112K
        .K111KK112K.
        ..K111112K..
        ..K111122K..
        .K112KK112K.
        K112K..K122K
        K12K....K22K
        .KK......KK.
        ............
        """,
    ),
    "ui_pencil" to pixelSprite(
        12, 12,
        """
        .........KK.
        ........K22K
        .......KK22K
        ......K1KKK.
        .....K112K..
        ....K112K...
        ...K112K....
        ..K112K.....
        .KWW2K......
        .KWWK.......
        .KKK........
        ............
        """,
    ),
    "ui_trash" to pixelSprite(
        12, 12,
        """
        ....KKKK....
        .KKKK11KKKK.
        K1111111112K
        KKKKKKKKKKKK
        .K1W111112K.
        .K1K1K1K2K..
        .K1K1K1K2K..
        .K1K1K1K2K..
        .K1K1K1K2K..
        .K11111122K.
        ..KKKKKKKK..
        ............
        """,
    ),
    "ui_gear" to pixelSprite(
        12, 12,
        """
        ....KKKK....
        .KK.K11K.KK.
        .K1K1111K1K.
        .K11111112K.
        ..K11KK12K..
        KK11K..K12KK
        K111K..K122K
        .K111KK112K.
        .K11111122K.
        .K1K1222K2K.
        .KK.K22K.KK.
        ....KKKK....
        """,
    ),
    "ui_lock" to pixelSprite(
        12, 12,
        """
        ............
        ....KKKK....
        ...K1111K...
        ..K1KKKK1K..
        ..K1K..K1K..
        .KKKKKKKKKK.
        .K11111111K.
        .K111KK111K.
        .K111KK112K.
        .K11111122K.
        .KKKKKKKKKK.
        ............
        """,
    ),
    "ui_question" to pixelSprite(
        12, 12,
        """
        ...KKKKKK...
        ..K1W1111K..
        .K1WKKKK11K.
        .KKK...K11K.
        ......K112K.
        .....K112K..
        ....K112K...
        ....K12K....
        ....KKKK....
        ....K11K....
        ....K12K....
        ....KKKK....
        """,
    ),
    "ui_pin" to pixelSprite(
        12, 12,
        """
        ....KKKK....
        ...KRWRRK...
        ...KRRRrK...
        ....KRrK....
        ...KKRrKK...
        ..KRRRRrrK..
        ..KKKKKKKK..
        .....KSK....
        .....KSK....
        .....KSK....
        .....KSK....
        ......K.....
        """,
    ),
)
