/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.data

import com.nsp.katholiki.core.Liturgy

/**
 * Traditional Catholic prayers in public-domain English (older translations, mostly from the
 * Raccolta and the Baltimore Catechism era) and the Rosary. Scripture for each mystery is read from
 * the bundled public-domain Bible.
 */
object Prayers {
    data class Prayer(val id: String, val title: String, val text: String, val group: String)

    const val SIGN_OF_THE_CROSS = "In the name of the Father, and of the Son, and of the Holy Spirit. Amen."
    const val OUR_FATHER = "Our Father, who art in heaven, hallowed be Thy name; Thy kingdom come; Thy will be done on earth as it is in heaven. Give us this day our daily bread; and forgive us our trespasses as we forgive those who trespass against us; and lead us not into temptation, but deliver us from evil. Amen."
    const val HAIL_MARY = "Hail Mary, full of grace, the Lord is with thee; blessed art thou among women, and blessed is the fruit of thy womb, Jesus. Holy Mary, Mother of God, pray for us sinners, now and at the hour of our death. Amen."
    const val GLORY_BE = "Glory be to the Father, and to the Son, and to the Holy Spirit. As it was in the beginning, is now, and ever shall be, world without end. Amen."
    const val APOSTLES_CREED = "I believe in God, the Father Almighty, Creator of heaven and earth; and in Jesus Christ, His only Son, our Lord; who was conceived by the Holy Spirit, born of the Virgin Mary, suffered under Pontius Pilate, was crucified, died, and was buried. He descended into hell; the third day He rose again from the dead; He ascended into heaven, and sitteth at the right hand of God, the Father Almighty; from thence He shall come to judge the living and the dead. I believe in the Holy Spirit, the holy Catholic Church, the communion of saints, the forgiveness of sins, the resurrection of the body, and life everlasting. Amen."
    const val FATIMA = "O my Jesus, forgive us our sins, save us from the fires of hell; lead all souls to Heaven, especially those who have most need of Thy mercy."
    const val HAIL_HOLY_QUEEN = "Hail, holy Queen, Mother of mercy, our life, our sweetness, and our hope. To thee do we cry, poor banished children of Eve; to thee do we send up our sighs, mourning and weeping in this valley of tears. Turn, then, most gracious Advocate, thine eyes of mercy toward us; and after this our exile show unto us the blessed fruit of thy womb, Jesus. O clement, O loving, O sweet Virgin Mary.\nV. Pray for us, O holy Mother of God.\nR. That we may be made worthy of the promises of Christ."
    const val ROSARY_CLOSING = "Let us pray. O God, whose only-begotten Son, by His life, death, and resurrection, has purchased for us the rewards of eternal life; grant, we beseech Thee, that meditating upon these mysteries of the Most Holy Rosary of the Blessed Virgin Mary, we may imitate what they contain and obtain what they promise, through the same Christ our Lord. Amen."

    private val list = listOf(
        Prayer("sign", "Sign of the Cross", SIGN_OF_THE_CROSS, "Basic prayers"),
        Prayer("our-father", "Our Father", OUR_FATHER, "Basic prayers"),
        Prayer("hail-mary", "Hail Mary", HAIL_MARY, "Basic prayers"),
        Prayer("glory-be", "Glory Be", GLORY_BE, "Basic prayers"),
        Prayer("apostles-creed", "Apostles' Creed", APOSTLES_CREED, "Basic prayers"),
        Prayer("nicene-creed", "Nicene Creed (traditional)", "I believe in one God, the Father Almighty, Maker of heaven and earth, and of all things visible and invisible. And in one Lord Jesus Christ, the only-begotten Son of God, born of the Father before all ages; God of God, Light of Light, true God of true God; begotten, not made; of one substance with the Father, by whom all things were made. Who for us men and for our salvation came down from heaven, and was incarnate by the Holy Spirit of the Virgin Mary, and was made man. He was crucified also for us, suffered under Pontius Pilate, and was buried. And the third day He rose again according to the Scriptures; and ascended into heaven, and sitteth at the right hand of the Father; and He shall come again with glory to judge the living and the dead; of whose kingdom there shall be no end. And in the Holy Spirit, the Lord and Giver of life, who proceedeth from the Father and the Son; who together with the Father and the Son is adored and glorified; who spoke by the prophets. And in one, holy, Catholic, and apostolic Church. I confess one baptism for the remission of sins. And I look for the resurrection of the dead, and the life of the world to come. Amen.", "Basic prayers"),
        Prayer("morning-offering", "Morning Offering", "O Jesus, through the Immaculate Heart of Mary, I offer Thee my prayers, works, joys, and sufferings of this day, for all the intentions of Thy Sacred Heart, in union with the Holy Sacrifice of the Mass throughout the world, in reparation for my sins, for the intentions of all our associates, and in particular for the intention recommended this month by the Holy Father. Amen.", "Morning and evening"),
        Prayer("guardian-angel", "Angel of God", "Angel of God, my guardian dear, to whom God's love commits me here, ever this day be at my side, to light and guard, to rule and guide. Amen.", "Morning and evening"),
        Prayer("st-patrick", "St Patrick's Breastplate (Christ be with me)", "Christ be with me, Christ within me, Christ behind me, Christ before me, Christ beside me, Christ to win me, Christ to comfort and restore me. Christ beneath me, Christ above me, Christ in quiet, Christ in danger, Christ in hearts of all that love me, Christ in mouth of friend and stranger.", "Morning and evening"),
        Prayer("evening", "Evening prayer", "O my God, I adore Thee, and I love Thee with all my heart. I thank Thee for having created me, made me a Christian, and preserved me this day. Pardon me the evil I have done this day, and if I have done any good, deign to accept it. Protect me while I take my rest, and deliver me from all dangers. May Thy grace be always with me and with all my dear ones. Amen.", "Morning and evening"),
        Prayer("eternal-rest", "Eternal Rest", "Eternal rest grant unto them, O Lord, and let perpetual light shine upon them. May they rest in peace. Amen. May their souls, and the souls of all the faithful departed, through the mercy of God, rest in peace. Amen.", "Morning and evening"),
        Prayer("grace-before", "Grace before meals", "Bless us, O Lord, and these Thy gifts, which we are about to receive from Thy bounty, through Christ our Lord. Amen.", "Meals"),
        Prayer("grace-after", "Grace after meals", "We give Thee thanks, Almighty God, for all Thy benefits, who livest and reignest world without end. Amen. May the souls of the faithful departed, through the mercy of God, rest in peace. Amen.", "Meals"),
        Prayer("angelus", "The Angelus", "V. The Angel of the Lord declared unto Mary.\nR. And she conceived of the Holy Spirit.\nHail Mary…\nV. Behold the handmaid of the Lord.\nR. Be it done unto me according to Thy word.\nHail Mary…\nV. And the Word was made flesh.\nR. And dwelt among us.\nHail Mary…\nV. Pray for us, O holy Mother of God.\nR. That we may be made worthy of the promises of Christ.\nLet us pray. Pour forth, we beseech Thee, O Lord, Thy grace into our hearts; that we, to whom the Incarnation of Christ, Thy Son, was made known by the message of an angel, may by His passion and cross be brought to the glory of His resurrection, through the same Christ our Lord. Amen.", "Marian prayers"),
        Prayer("regina-caeli", "Regina Caeli (Easter season)", "Queen of Heaven, rejoice, alleluia.\nFor He whom thou didst merit to bear, alleluia,\nhas risen, as He said, alleluia.\nPray for us to God, alleluia.\nV. Rejoice and be glad, O Virgin Mary, alleluia.\nR. For the Lord has truly risen, alleluia.\nLet us pray. O God, who gave joy to the world through the resurrection of Thy Son, our Lord Jesus Christ, grant, we beseech Thee, that through the intercession of the Virgin Mary, His Mother, we may obtain the joys of everlasting life, through the same Christ our Lord. Amen.", "Marian prayers"),
        Prayer("hail-holy-queen", "Hail, Holy Queen", HAIL_HOLY_QUEEN, "Marian prayers"),
        Prayer("memorare", "The Memorare", "Remember, O most gracious Virgin Mary, that never was it known that anyone who fled to thy protection, implored thy help, or sought thy intercession was left unaided. Inspired by this confidence, I fly unto thee, O Virgin of virgins, my Mother; to thee do I come, before thee I stand, sinful and sorrowful. O Mother of the Word Incarnate, despise not my petitions, but in thy mercy hear and answer me. Amen.", "Marian prayers"),
        Prayer("sub-tuum", "We fly to thy patronage (Sub tuum)", "We fly to thy patronage, O holy Mother of God; despise not our petitions in our necessities, but deliver us always from all dangers, O glorious and blessed Virgin. Amen.", "Marian prayers"),
        Prayer("magnificat", "The Magnificat (Luke 1:46–55, Douay)", "My soul doth magnify the Lord. And my spirit hath rejoiced in God my Saviour. Because he hath regarded the humility of his handmaid; for behold from henceforth all generations shall call me blessed. Because he that is mighty hath done great things to me; and holy is his name. And his mercy is from generation unto generations, to them that fear him. He hath shewed might in his arm: he hath scattered the proud in the conceit of their heart. He hath put down the mighty from their seat, and hath exalted the humble. He hath filled the hungry with good things; and the rich he hath sent empty away. He hath received Israel his servant, being mindful of his mercy: as he spoke to our fathers, to Abraham and to his seed for ever.", "Marian prayers"),
        Prayer("contrition", "Act of Contrition", "O my God, I am heartily sorry for having offended Thee, and I detest all my sins, because I dread the loss of heaven and the pains of hell; but most of all because they offend Thee, my God, who art all-good and deserving of all my love. I firmly resolve, with the help of Thy grace, to confess my sins, to do penance, and to amend my life. Amen.", "Confession and Mass"),
        Prayer("faith", "Act of Faith", "O my God, I firmly believe that Thou art one God in three divine Persons, Father, Son, and Holy Spirit; I believe that Thy divine Son became man and died for our sins, and that He will come to judge the living and the dead. I believe these and all the truths which the holy Catholic Church teaches, because Thou hast revealed them, who canst neither deceive nor be deceived. Amen.", "Acts of the virtues"),
        Prayer("hope", "Act of Hope", "O my God, relying on Thy almighty power and infinite mercy and promises, I hope to obtain pardon of my sins, the help of Thy grace, and life everlasting, through the merits of Jesus Christ, my Lord and Redeemer. Amen.", "Acts of the virtues"),
        Prayer("love", "Act of Love", "O my God, I love Thee above all things, with my whole heart and soul, because Thou art all-good and worthy of all love. I love my neighbour as myself for the love of Thee. I forgive all who have injured me, and ask pardon of all whom I have injured. Amen.", "Acts of the virtues"),
        Prayer("anima-christi", "Anima Christi", "Soul of Christ, sanctify me. Body of Christ, save me. Blood of Christ, inebriate me. Water from the side of Christ, wash me. Passion of Christ, strengthen me. O good Jesus, hear me. Within Thy wounds hide me. Suffer me not to be separated from Thee. From the malicious enemy defend me. In the hour of my death call me, and bid me come unto Thee, that with Thy saints I may praise Thee for ever and ever. Amen.", "Confession and Mass"),
        Prayer("spiritual-communion", "Act of Spiritual Communion (St Alphonsus)", "My Jesus, I believe that Thou art present in the Most Holy Sacrament. I love Thee above all things, and I desire to receive Thee into my soul. Since I cannot at this moment receive Thee sacramentally, come at least spiritually into my heart. I embrace Thee as if Thou wert already there, and unite myself wholly to Thee. Never permit me to be separated from Thee. Amen.", "Confession and Mass"),
        Prayer("before-crucifix", "Prayer before a Crucifix", "Behold, O kind and most sweet Jesus, I cast myself upon my knees in Thy sight, and with the most fervent desire of my soul I pray and beseech Thee that Thou wouldst impress upon my heart lively sentiments of faith, hope, and charity, with true repentance for my sins, and a firm desire of amendment, whilst with deep affection and grief of soul I ponder within myself and mentally contemplate Thy five most precious wounds, having before my eyes that which David spoke in prophecy of Thee, O good Jesus: \"They have pierced my hands and my feet; they have numbered all my bones.\" Amen.", "Confession and Mass"),
        Prayer("come-holy-spirit", "Come, Holy Spirit", "Come, Holy Spirit, fill the hearts of Thy faithful and kindle in them the fire of Thy love.\nV. Send forth Thy Spirit and they shall be created.\nR. And Thou shalt renew the face of the earth.\nLet us pray. O God, who didst instruct the hearts of the faithful by the light of the Holy Spirit, grant that by the same Spirit we may be truly wise and ever rejoice in His consolation, through Christ our Lord. Amen.", "Holy Spirit"),
        Prayer("st-michael", "Prayer to St Michael", "Saint Michael the Archangel, defend us in battle; be our safeguard against the wickedness and snares of the devil. May God rebuke him, we humbly pray; and do thou, O Prince of the heavenly host, by the power of God, thrust into hell Satan and all the evil spirits who prowl about the world seeking the ruin of souls. Amen.", "Saints"),
        Prayer("st-joseph", "Prayer to St Joseph (Pope Leo XIII)", "To thee, O blessed Joseph, do we have recourse in our tribulation, and having implored the help of thy most holy Spouse, we confidently invoke thy patronage also. Through that charity which bound thee to the Immaculate Virgin Mother of God and through the paternal love with which thou didst embrace the Child Jesus, we humbly beg thee graciously to regard the inheritance which Jesus Christ has purchased by His Blood, and with thy power and strength to aid us in our necessities. O most watchful guardian of the Holy Family, defend the chosen children of Jesus Christ; O most loving father, ward off from us every contagion of error and corrupting influence; O our most mighty protector, be propitious to us and from heaven assist us in our struggle with the power of darkness. As once thou didst rescue the Child Jesus from deadly peril, so now protect God's Holy Church from the snares of the enemy and from all adversity. Shield, too, each one of us by thy constant protection, so that, supported by thy example and thy aid, we may be able to live piously, to die in holiness, and to obtain eternal happiness in heaven. Amen.", "Saints"),
        Prayer("st-francis", "Prayer of St Francis", "Lord, make me an instrument of Thy peace. Where there is hatred, let me sow love; where there is injury, pardon; where there is doubt, faith; where there is despair, hope; where there is darkness, light; and where there is sadness, joy. O Divine Master, grant that I may not so much seek to be consoled as to console; to be understood as to understand; to be loved as to love. For it is in giving that we receive; it is in pardoning that we are pardoned; and it is in dying that we are born to eternal life. Amen.", "Saints"),
        Prayer("suscipe", "Suscipe (St Ignatius)", "Take, O Lord, and receive all my liberty, my memory, my understanding, and my whole will, all that I have and possess. Thou hast given all to me; to Thee, O Lord, I return it. All is Thine; dispose of it wholly according to Thy will. Give me Thy love and Thy grace, for this is enough for me.", "Saints"),
        Prayer("divine-praises", "The Divine Praises", "Blessed be God.\nBlessed be His holy name.\nBlessed be Jesus Christ, true God and true man.\nBlessed be the name of Jesus.\nBlessed be His most Sacred Heart.\nBlessed be His most Precious Blood.\nBlessed be Jesus in the most holy Sacrament of the altar.\nBlessed be the Holy Spirit, the Paraclete.\nBlessed be the great Mother of God, Mary most holy.\nBlessed be her holy and Immaculate Conception.\nBlessed be her glorious Assumption.\nBlessed be the name of Mary, Virgin and Mother.\nBlessed be Saint Joseph, her most chaste spouse.\nBlessed be God in His angels and in His saints.", "Praise"),
        Prayer("te-deum", "Te Deum", "We praise Thee, O God: we acknowledge Thee to be the Lord. All the earth doth worship Thee, the Father everlasting. To Thee all angels cry aloud, the heavens and all the powers therein. To Thee cherubim and seraphim continually do cry: Holy, holy, holy, Lord God of Sabaoth; heaven and earth are full of the majesty of Thy glory. The glorious company of the apostles praise Thee. The goodly fellowship of the prophets praise Thee. The noble army of martyrs praise Thee. The holy Church throughout all the world doth acknowledge Thee: the Father, of an infinite majesty; Thine adorable, true, and only Son; also the Holy Ghost, the Comforter. Thou art the King of glory, O Christ. Thou art the everlasting Son of the Father. When Thou tookest upon Thee to deliver man, Thou didst not abhor the Virgin's womb. When Thou hadst overcome the sharpness of death, Thou didst open the kingdom of heaven to all believers. Thou sittest at the right hand of God, in the glory of the Father. We believe that Thou shalt come to be our Judge. We therefore pray Thee, help Thy servants, whom Thou hast redeemed with Thy precious blood. Make them to be numbered with Thy saints in glory everlasting. O Lord, save Thy people, and bless Thine heritage. Govern them, and lift them up for ever. Day by day we magnify Thee; and we worship Thy name, ever world without end. Vouchsafe, O Lord, to keep us this day without sin. O Lord, have mercy upon us, have mercy upon us. O Lord, let Thy mercy lighten upon us, as our trust is in Thee. O Lord, in Thee have I trusted; let me never be confounded.", "Praise"),
    )

    private const val LITANY_OPEN = "Lord, have mercy. — Lord, have mercy.\nChrist, have mercy. — Christ, have mercy.\nLord, have mercy. — Lord, have mercy.\nChrist, hear us. — Christ, graciously hear us.\nGod the Father of heaven, — have mercy on us.\nGod the Son, Redeemer of the world, — have mercy on us.\nGod the Holy Spirit, — have mercy on us.\nHoly Trinity, one God, — have mercy on us.\n"
    private const val LITANY_LAMB = "Lamb of God, who takest away the sins of the world, — spare us, O Lord.\nLamb of God, who takest away the sins of the world, — graciously hear us, O Lord.\nLamb of God, who takest away the sins of the world, — have mercy on us.\n"

    private fun litany(response: String, invocations: List<String>) = invocations.joinToString("\n") { "$it, — $response." }

    val litanies = listOf(
        Prayer("litany-loreto", "Litany of the Blessed Virgin Mary (Loreto)", LITANY_OPEN + litany("pray for us", listOf(
            "Holy Mary", "Holy Mother of God", "Holy Virgin of virgins", "Mother of Christ", "Mother of the Church", "Mother of mercy",
            "Mother of divine grace", "Mother of hope", "Mother most pure", "Mother most chaste", "Mother inviolate", "Mother undefiled",
            "Mother most amiable", "Mother most admirable", "Mother of good counsel", "Mother of our Creator", "Mother of our Saviour",
            "Virgin most prudent", "Virgin most venerable", "Virgin most renowned", "Virgin most powerful", "Virgin most merciful",
            "Virgin most faithful", "Mirror of justice", "Seat of wisdom", "Cause of our joy", "Spiritual vessel", "Vessel of honour",
            "Singular vessel of devotion", "Mystical rose", "Tower of David", "Tower of ivory", "House of gold", "Ark of the covenant",
            "Gate of heaven", "Morning star", "Health of the sick", "Refuge of sinners", "Solace of migrants", "Comforter of the afflicted",
            "Help of Christians", "Queen of angels", "Queen of patriarchs", "Queen of prophets", "Queen of apostles", "Queen of martyrs",
            "Queen of confessors", "Queen of virgins", "Queen of all saints", "Queen conceived without original sin",
            "Queen assumed into heaven", "Queen of the most holy Rosary", "Queen of families", "Queen of peace",
        )) + "\n" + LITANY_LAMB + "V. Pray for us, O holy Mother of God.\nR. That we may be made worthy of the promises of Christ.\n" +
            "Let us pray. Grant, we beseech Thee, O Lord God, that we Thy servants may enjoy perpetual health of mind and body; and by the glorious intercession of the Blessed Mary, ever Virgin, may be delivered from present sorrow, and obtain eternal joy. Through Christ our Lord. Amen.", "Litanies"),
        Prayer("litany-holy-name", "Litany of the Holy Name of Jesus", LITANY_OPEN + litany("have mercy on us", listOf(
            "Jesus, Son of the living God", "Jesus, splendour of the Father", "Jesus, brightness of eternal light", "Jesus, King of glory",
            "Jesus, sun of justice", "Jesus, Son of the Virgin Mary", "Jesus, most amiable", "Jesus, most admirable", "Jesus, the mighty God",
            "Jesus, Father of the world to come", "Jesus, angel of great counsel", "Jesus, most powerful", "Jesus, most patient",
            "Jesus, most obedient", "Jesus, meek and humble of heart", "Jesus, lover of chastity", "Jesus, lover of us",
            "Jesus, God of peace", "Jesus, author of life", "Jesus, model of virtues", "Jesus, zealous for souls", "Jesus, our God",
            "Jesus, our refuge", "Jesus, father of the poor", "Jesus, treasure of the faithful", "Jesus, good Shepherd",
            "Jesus, true light", "Jesus, eternal wisdom", "Jesus, infinite goodness", "Jesus, our way and our life",
            "Jesus, joy of angels", "Jesus, King of patriarchs", "Jesus, master of the apostles", "Jesus, teacher of the evangelists",
            "Jesus, strength of martyrs", "Jesus, light of confessors", "Jesus, purity of virgins", "Jesus, crown of all saints",
        )) + "\n" + LITANY_LAMB + "Jesus, hear us. — Jesus, graciously hear us.\n" +
            "Let us pray. O Lord Jesus Christ, who hast said: Ask and you shall receive; seek and you shall find; knock and it shall be opened unto you; grant, we beseech Thee, to us who ask the gift of Thy most divine love, that we may ever love Thee with all our hearts, in all our words and actions, and never cease from praising Thee. Who livest and reignest, world without end. Amen.", "Litanies"),
        Prayer("litany-sacred-heart", "Litany of the Sacred Heart of Jesus", LITANY_OPEN + litany("have mercy on us", listOf(
            "Heart of Jesus, Son of the Eternal Father", "Heart of Jesus, formed by the Holy Spirit in the womb of the Virgin Mother",
            "Heart of Jesus, substantially united to the Word of God", "Heart of Jesus, of infinite majesty",
            "Heart of Jesus, sacred temple of God", "Heart of Jesus, tabernacle of the Most High", "Heart of Jesus, house of God and gate of heaven",
            "Heart of Jesus, burning furnace of charity", "Heart of Jesus, abode of justice and love", "Heart of Jesus, full of goodness and love",
            "Heart of Jesus, abyss of all virtues", "Heart of Jesus, most worthy of all praise", "Heart of Jesus, king and centre of all hearts",
            "Heart of Jesus, in whom are all the treasures of wisdom and knowledge", "Heart of Jesus, in whom dwells the fullness of divinity",
            "Heart of Jesus, in whom the Father was well pleased", "Heart of Jesus, of whose fullness we have all received",
            "Heart of Jesus, desire of the everlasting hills", "Heart of Jesus, patient and most merciful",
            "Heart of Jesus, enriching all who invoke Thee", "Heart of Jesus, fountain of life and holiness",
            "Heart of Jesus, propitiation for our sins", "Heart of Jesus, loaded down with opprobrium", "Heart of Jesus, bruised for our offences",
            "Heart of Jesus, obedient unto death", "Heart of Jesus, pierced with a lance", "Heart of Jesus, source of all consolation",
            "Heart of Jesus, our life and resurrection", "Heart of Jesus, our peace and reconciliation", "Heart of Jesus, victim for sin",
            "Heart of Jesus, salvation of those who trust in Thee", "Heart of Jesus, hope of those who die in Thee",
            "Heart of Jesus, delight of all the saints",
        )) + "\n" + LITANY_LAMB + "V. Jesus, meek and humble of heart.\nR. Make our hearts like unto Thine.\n" +
            "Let us pray. Almighty and eternal God, look upon the Heart of Thy most beloved Son and upon the praises and satisfaction which He offers Thee in the name of sinners; and to those who implore Thy mercy, in Thy great goodness grant forgiveness in the name of the same Jesus Christ, Thy Son, who liveth and reigneth with Thee, world without end. Amen.", "Litanies"),
        Prayer("litany-st-joseph", "Litany of St Joseph", LITANY_OPEN + "Holy Mary, — pray for us.\n" + litany("pray for us", listOf(
            "Saint Joseph", "Renowned offspring of David", "Light of patriarchs", "Spouse of the Mother of God", "Chaste guardian of the Virgin",
            "Foster father of the Son of God", "Diligent protector of Christ", "Head of the Holy Family", "Joseph most just",
            "Joseph most chaste", "Joseph most prudent", "Joseph most strong", "Joseph most obedient", "Joseph most faithful",
            "Mirror of patience", "Lover of poverty", "Model of artisans", "Glory of home life", "Guardian of virgins",
            "Pillar of families", "Solace of the wretched", "Hope of the sick", "Patron of the dying", "Terror of demons",
            "Protector of Holy Church",
        )) + "\n" + LITANY_LAMB + "V. He made him the lord of His household.\nR. And prince over all His possessions.\n" +
            "Let us pray. O God, who in Thy ineffable providence didst vouchsafe to choose blessed Joseph to be the spouse of Thy most holy Mother, grant, we beseech Thee, that he whom we venerate as our protector on earth may be our intercessor in heaven. Who livest and reignest world without end. Amen.", "Litanies"),
    )

    val all: List<Prayer> get() = list + litanies

    // ---------------- Rosary ----------------

    data class Mystery(val title: String, val fruit: String, val reference: String)

    val mysteries: Map<Liturgy.Mysteries, List<Mystery>> = mapOf(
        Liturgy.Mysteries.JOYFUL to listOf(
            Mystery("The Annunciation", "Humility", "Luke 1:28"),
            Mystery("The Visitation", "Love of neighbour", "Luke 1:42"),
            Mystery("The Nativity", "Poverty of spirit", "Luke 2:7"),
            Mystery("The Presentation in the Temple", "Obedience", "Luke 2:22"),
            Mystery("The Finding in the Temple", "Joy in finding Jesus", "Luke 2:46"),
        ),
        Liturgy.Mysteries.LUMINOUS to listOf(
            Mystery("The Baptism of the Lord", "Openness to the Holy Spirit", "Matthew 3:17"),
            Mystery("The Wedding at Cana", "To Jesus through Mary", "John 2:5"),
            Mystery("The Proclamation of the Kingdom", "Repentance and trust in God", "Mark 1:15"),
            Mystery("The Transfiguration", "Desire for holiness", "Matthew 17:5"),
            Mystery("The Institution of the Eucharist", "Adoration", "Matthew 26:26"),
        ),
        Liturgy.Mysteries.SORROWFUL to listOf(
            Mystery("The Agony in the Garden", "Sorrow for sin", "Luke 22:44"),
            Mystery("The Scourging at the Pillar", "Purity", "John 19:1"),
            Mystery("The Crowning with Thorns", "Courage", "Matthew 27:29"),
            Mystery("The Carrying of the Cross", "Patience", "John 19:17"),
            Mystery("The Crucifixion", "Perseverance", "Luke 23:46"),
        ),
        Liturgy.Mysteries.GLORIOUS to listOf(
            Mystery("The Resurrection", "Faith", "Mark 16:6"),
            Mystery("The Ascension", "Hope", "Mark 16:19"),
            Mystery("The Descent of the Holy Spirit", "Love of God", "Acts 2:4"),
            Mystery("The Assumption of Mary", "Grace of a happy death", "Revelation 12:1"),
            Mystery("The Coronation of Mary", "Trust in Mary's intercession", "Judith 15:9"),
        ),
    )

    /** One step of the Rosary: what to pray and which bead it is on (−1 for none). */
    data class Step(val title: String, val text: String, val bead: Int, val decade: Int = -1, val mystery: Mystery? = null)

    /**
     * The whole Rosary in order. Beads are numbered round the chain: 0 crucifix, 1 the first large bead,
     * 2–4 the three small beads, 5 the next large bead, then for each decade 10 small beads and a large one.
     */
    fun rosary(set: Liturgy.Mysteries, withFatima: Boolean = true, withLitany: Boolean = false): List<Step> {
        val steps = ArrayList<Step>()
        steps += Step("Sign of the Cross", SIGN_OF_THE_CROSS, 0)
        steps += Step("Apostles' Creed", APOSTLES_CREED, 0)
        steps += Step("Our Father", OUR_FATHER, 1)
        for (i in 0 until 3) steps += Step("Hail Mary (${i + 1} of 3) — for faith, hope and charity", HAIL_MARY, 2 + i)
        steps += Step("Glory Be", GLORY_BE, 5)
        val ms = mysteries.getValue(set)
        var bead = 5
        ms.forEachIndexed { d, m ->
            steps += Step("${ordinal(d + 1)} ${set.title} Mystery: ${m.title}", "Fruit of the mystery: ${m.fruit}.", bead, d, m)
            steps += Step("Our Father", OUR_FATHER, bead, d, m)
            for (h in 1..10) steps += Step("Hail Mary ($h of 10)", HAIL_MARY, bead + h, d, m)
            bead += 11
            steps += Step("Glory Be", GLORY_BE, bead.coerceAtMost(59), d, m)
            if (withFatima) steps += Step("Fatima Prayer", FATIMA, bead.coerceAtMost(59), d, m)
        }
        steps += Step("Hail, Holy Queen", HAIL_HOLY_QUEEN, -1)
        if (withLitany) steps += Step("Litany of Loreto", litanies.first().text, -1)
        steps += Step("Concluding prayer", ROSARY_CLOSING, -1)
        steps += Step("Sign of the Cross", SIGN_OF_THE_CROSS, -1)
        return steps
    }

    /** Beads on a five-decade rosary: crucifix + 5 on the pendant + 5 × (10 + 1) − 1 shared = 60 positions (0–59). */
    const val BEADS = 60

    private fun ordinal(n: Int) = when (n) { 1 -> "First"; 2 -> "Second"; 3 -> "Third"; 4 -> "Fourth"; else -> "Fifth" }
}
