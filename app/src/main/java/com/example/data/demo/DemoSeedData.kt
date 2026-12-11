package com.example.data.demo

import com.example.data.model.Announcement
import com.example.data.model.AudioFile
import com.example.data.model.ChoirDataset
import com.example.data.model.ChoirEvent
import com.example.data.model.Invitation
import com.example.data.model.LiturgicalCalendarEntry
import com.example.data.model.LiturgicalReading
import com.example.data.model.Partition
import com.example.data.model.Profile
import com.example.data.model.RoleRecord

object DemoSeedData {

    fun createInitialDataset(): ChoirDataset = ChoirDataset(
        roles = listOf(
            RoleRecord(
                id = "role-admin",
                code = "admin",
                label = "Administrateur",
                description = "Gestion complète des membres, invitations, partitions, liturgie et annonces."
            ),
            RoleRecord(
                id = "role-chef",
                code = "chef_choeur",
                label = "Chef de chœur",
                description = "Ajout des partitions PDF, association audio MP3 et planification des répétitions."
            ),
            RoleRecord(
                id = "role-liturgiste",
                code = "liturgiste",
                label = "Liturgiste",
                description = "Publication des lectures dominicales, couleurs liturgiques et annonces paroissiales."
            ),
            RoleRecord(
                id = "role-choriste",
                code = "choriste",
                label = "Choriste",
                description = "Accès aux partitions, lecture audio par pupitre, calendrier et lectures."
            )
        ),
        profiles = listOf(
            Profile(
                id = "demo-admin-1",
                email = "admin@choralesaintnicolas.demo",
                fullName = "Père Claire-Marie Bernard (Démo)",
                voicePart = "Direction",
                roleCode = "admin",
                isSuspended = false,
                phone = "+33 6 00 00 01 01",
                joinedAt = "2024-09-01"
            ),
            Profile(
                id = "demo-chef-2",
                email = "chef@choralesaintnicolas.demo",
                fullName = "Maître Jean-Baptiste Moreau (Démo)",
                voicePart = "Direction",
                roleCode = "chef_choeur",
                isSuspended = false,
                phone = "+33 6 00 00 02 02",
                joinedAt = "2024-09-08"
            ),
            Profile(
                id = "demo-choriste-3",
                email = "choriste@choralesaintnicolas.demo",
                fullName = "Marie-Liesse Dupont (Démo)",
                voicePart = "Soprano",
                roleCode = "choriste",
                isSuspended = false,
                phone = "+33 6 00 00 03 03",
                joinedAt = "2025-01-12"
            ),
            Profile(
                id = "demo-liturgiste-4",
                email = "liturgie@choralesaintnicolas.demo",
                fullName = "Thomas Lefèvre (Démo)",
                voicePart = "Ténor",
                roleCode = "liturgiste",
                isSuspended = false,
                phone = "+33 6 00 00 04 04",
                joinedAt = "2025-02-04"
            ),
            Profile(
                id = "demo-suspendu-5",
                email = "ancien@choralesaintnicolas.demo",
                fullName = "Luc Martin (Compte suspendu Démo)",
                voicePart = "Basse",
                roleCode = "choriste",
                isSuspended = true,
                joinedAt = "2024-10-18"
            )
        ),
        invitations = listOf(
            Invitation(
                id = "inv-demo-1",
                email = "nouveau.tenor@choralesaintnicolas.demo",
                inviteCode = "NICOLAS-AVENT-2026",
                roleCode = "choriste",
                voicePart = "Ténor",
                invitedBy = "demo-admin-1",
                status = "pending",
                note = "Bienvenue au pupitre Ténor pour la préparation de Noël.",
                expiresAt = "2026-12-31",
                createdAt = "2026-12-08"
            ),
            Invitation(
                id = "inv-demo-2",
                email = "alto.accueil@choralesaintnicolas.demo",
                inviteCode = "ALTO-NOEL-408",
                roleCode = "choriste",
                voicePart = "Alto",
                invitedBy = "demo-admin-1",
                status = "pending",
                note = "Invitation de démonstration pour test d'inscription.",
                expiresAt = "2026-12-28",
                createdAt = "2026-12-09"
            ),
            Invitation(
                id = "inv-demo-3",
                email = "choriste@choralesaintnicolas.demo",
                inviteCode = "NICOLAS-2025-SOP",
                roleCode = "choriste",
                voicePart = "Soprano",
                invitedBy = "demo-admin-1",
                status = "accepted",
                note = "Compte choriste activé.",
                expiresAt = "2026-01-15",
                createdAt = "2025-01-10"
            )
        ),
        partitions = listOf(
            Partition(
                id = "part-1",
                title = "Veni, Veni Emmanuel",
                composer = "Traditionnel grégorien / Harm. Z. Kodály",
                liturgicalSeason = "Avent",
                liturgicalUsage = "Chant d'entrée",
                voiceParts = "SATB",
                keySignature = "Mi mineur",
                lyricsExcerpt = "Veni, veni, Emmanuel, captivum solve Israel, qui gemit in exsilio, privatus Dei Filio. Gaude! Gaude! Emmanuel nascetur pro te, Israel.",
                pdfStoragePath = "demo://veni_emmanuel.pdf",
                pdfFileName = "Veni_Veni_Emmanuel_SATB.pdf",
                createdAt = "2026-11-28"
            ),
            Partition(
                id = "part-2",
                title = "Ave Verum Corpus (K. 618)",
                composer = "Wolfgang Amadeus Mozart",
                liturgicalSeason = "Temps Ordinaire",
                liturgicalUsage = "Communion",
                voiceParts = "SATB & Orgue",
                keySignature = "Ré majeur",
                lyricsExcerpt = "Ave verum corpus, natum de Maria Virgine, vere passum, immolatum in cruce pro homine...",
                pdfStoragePath = "demo://ave_verum.pdf",
                pdfFileName = "Mozart_Ave_Verum_Corpus_K618.pdf",
                createdAt = "2026-11-20"
            ),
            Partition(
                id = "part-3",
                title = "Cantique de Jean Racine (Op. 11)",
                composer = "Gabriel Fauré",
                liturgicalSeason = "Avent",
                liturgicalUsage = "Méditation / Offertoire",
                voiceParts = "SATB",
                keySignature = "Ré bémol majeur",
                lyricsExcerpt = "Verbe égal au Très-Haut, notre unique espérance, Jour éternel de la terre et des cieux...",
                pdfStoragePath = "demo://cantique_jean_racine.pdf",
                pdfFileName = "Faure_Cantique_Jean_Racine.pdf",
                createdAt = "2026-11-15"
            ),
            Partition(
                id = "part-4",
                title = "Puer Natus in Bethlehem",
                composer = "Michael Praetorius",
                liturgicalSeason = "Noël",
                liturgicalUsage = "Sortie / Noël",
                voiceParts = "SATB",
                keySignature = "Sol majeur",
                lyricsExcerpt = "Puer natus in Bethlehem, alleluia. Unde gaudet Jerusalem, alleluia, alleluia.",
                pdfStoragePath = "demo://puer_natus.pdf",
                pdfFileName = "Praetorius_Puer_Natus_Bethlehem.pdf",
                createdAt = "2026-12-01"
            ),
            Partition(
                id = "part-5",
                title = "Ubi Caritas et Amor",
                composer = "Maurice Duruflé",
                liturgicalSeason = "Carême",
                liturgicalUsage = "Offertoire",
                voiceParts = "SAATBB",
                keySignature = "Fa majeur",
                lyricsExcerpt = "Ubi caritas et amor, Deus ibi est. Congregavit nos in unum Christi amor.",
                pdfStoragePath = "demo://ubi_caritas.pdf",
                pdfFileName = "Durufle_Ubi_Caritas.pdf",
                createdAt = "2026-11-10"
            )
        ),
        audioFiles = listOf(
            AudioFile("aud-1", "part-1", "Chœur complet (Tutti)", "Tutti", 42, "demo://synth/part-1/tutti"),
            AudioFile("aud-2", "part-1", "Voix Soprano (guide)", "Soprano", 42, "demo://synth/part-1/soprano"),
            AudioFile("aud-3", "part-1", "Voix Alto (guide)", "Alto", 42, "demo://synth/part-1/alto"),
            AudioFile("aud-4", "part-1", "Voix Ténor (guide)", "Ténor", 42, "demo://synth/part-1/tenor"),
            AudioFile("aud-5", "part-1", "Voix Basse (guide)", "Basse", 42, "demo://synth/part-1/basse"),
            AudioFile("aud-6", "part-2", "Ave Verum — Chœur complet", "Tutti", 48, "demo://synth/part-2/tutti"),
            AudioFile("aud-7", "part-2", "Ave Verum — Soprano", "Soprano", 48, "demo://synth/part-2/soprano"),
            AudioFile("aud-8", "part-3", "Cantique — Chœur complet", "Tutti", 54, "demo://synth/part-3/tutti"),
            AudioFile("aud-9", "part-4", "Puer Natus — Chœur complet", "Tutti", 36, "demo://synth/part-4/tutti"),
            AudioFile("aud-10", "part-5", "Ubi Caritas — Tutti", "Tutti", 45, "demo://synth/part-5/tutti")
        ),
        calendarEntries = listOf(
            LiturgicalCalendarEntry(
                id = "cal-1",
                celebrationDate = "2026-12-13",
                liturgicalSeason = "Avent",
                liturgicalColor = "Rose",
                celebrationTitle = "3e Dimanche de l'Avent (Gaudete)",
                sundayCycle = "Année B",
                notes = "Orgue en plein jeu autorisé pour le dimanche de la joie ; entrées en polyphonie SATB."
            ),
            LiturgicalCalendarEntry(
                id = "cal-2",
                celebrationDate = "2026-12-20",
                liturgicalSeason = "Avent",
                liturgicalColor = "Violet",
                celebrationTitle = "4e Dimanche de l'Avent",
                sundayCycle = "Année B",
                notes = "Répétition générale à 9h15 en sacristie."
            ),
            LiturgicalCalendarEntry(
                id = "cal-3",
                celebrationDate = "2026-12-24",
                liturgicalSeason = "Noël",
                liturgicalColor = "Blanc",
                celebrationTitle = "Veillée & Messe de la Nuit de Noël",
                sundayCycle = "Solennité",
                notes = "Tenue de chœur complète exigée dès 22h15."
            )
        ),
        readings = listOf(
            LiturgicalReading(
                id = "read-1",
                calendarId = "cal-1",
                celebrationDate = "2026-12-13",
                celebrationTitle = "3e Dimanche de l'Avent (Gaudete)",
                firstReadingRef = "Isaïe 61, 1-2a.10-11",
                firstReadingText = "L'esprit du Seigneur Dieu est sur moi parce que le Seigneur m'a consacré par l'onction. Il m'a envoyé annoncer la bonne nouvelle aux humbles, guérir ceux qui ont le cœur brisé, proclamer aux captifs leur délivrance...",
                psalmRef = "Cantique de Marie (Lc 1)",
                psalmRefrain = "Mon âme exulte en mon Dieu.",
                psalmText = "Mon âme exalte le Seigneur, exulte mon esprit en Dieu, mon Sauveur ! Il s'est penché sur son humble servante ; désormais tous les âges me diront bienheureuse.",
                secondReadingRef = "1 Thessaloniciens 5, 16-24",
                secondReadingText = "Frères, soyez toujours dans la joie, priez sans relâche, rendez grâce en toute circonstance : c'est la volonté de Dieu à votre égard dans le Christ Jésus.",
                gospelRef = "Jean 1, 6-8.19-28",
                gospelText = "Il y eut un homme envoyé par Dieu ; son nom était Jean. Il est venu comme témoin, pour rendre témoignage à la Lumière, afin que tous croient par lui. « Moi, je suis la voix de celui qui crie dans le désert : Redressez le chemin du Seigneur. »",
                documentStoragePath = "demo://feuille_messe_gaudete.pdf"
            ),
            LiturgicalReading(
                id = "read-2",
                calendarId = "cal-3",
                celebrationDate = "2026-12-24",
                celebrationTitle = "Messe de la Nuit de Noël",
                firstReadingRef = "Isaïe 9, 1-6",
                firstReadingText = "Le peuple qui marchait dans les ténèbres a vu se lever une grande lumière ; et sur les habitants du pays de l'ombre, une lumière a resplendi. Oui, un enfant nous est né, un fils nous a été donné !",
                psalmRef = "Psaume 95 (96)",
                psalmRefrain = "Aujourd'hui, un Sauveur nous est né : c'est le Christ, le Seigneur !",
                psalmText = "Chantez au Seigneur un chant nouveau, chantez au Seigneur, terre entière, chantez au Seigneur et bénissez son nom !",
                secondReadingRef = "Tite 2, 11-14",
                secondReadingText = "Bien-aimé, la grâce de Dieu s'est manifestée pour le salut de tous les hommes. Elle nous apprend à renoncer à l'impiété et à vivre dans le monde présent avec justice et piété.",
                gospelRef = "Luc 2, 1-14",
                gospelText = "En ces jours-là, parut un édit de l'empereur Auguste... Marie mit au monde son fils premier-né ; elle l'emmaillota et le coucha dans une mangeoire. Et soudain, il y eut avec l'ange une troupe céleste innombrable qui louait Dieu : « Gloire à Dieu au plus haut des cieux ! »",
                documentStoragePath = "demo://livret_veillée_noel.pdf"
            )
        ),
        events = listOf(
            ChoirEvent(
                id = "evt-1",
                title = "Répétition hebdomadaire — Programme Avent & Noël",
                eventType = "Répétition",
                eventDatetime = "2026-12-11 20:00",
                location = "Crypte Saint Nicolas, Rue de l'Église",
                dressCode = "Tenue libre, porte-vues noir",
                description = "Travail par pupitres (45 min) sur Veni Emmanuel et Puer Natus, puis tutti avec orgue."
            ),
            ChoirEvent(
                id = "evt-2",
                title = "Messe du 3e Dimanche de l'Avent (Gaudete)",
                eventType = "Messe",
                eventDatetime = "2026-12-13 10:30",
                location = "Église Saint Nicolas (Chœur & Tribune)",
                dressCode = "Aube blanche et médaille de la chorale",
                description = "Rendez-vous à 9h30 précises pour l'échauffement vocal. Entrée : Veni Emmanuel."
            ),
            ChoirEvent(
                id = "evt-3",
                title = "Concert de l'Avent aux Chandelles",
                eventType = "Concert",
                eventDatetime = "2026-12-19 20:30",
                location = "Nef de l'Église Saint Nicolas",
                dressCode = "Tenue de concert sombre & étole bordeaux",
                description = "Programme Fauré, Mozart et chants traditionnels de Noël. Raccord acoustique à 18h30."
            ),
            ChoirEvent(
                id = "evt-4",
                title = "Veillée & Messe de Minuit de Noël",
                eventType = "Veillée",
                eventDatetime = "2026-12-24 22:30",
                location = "Église Saint Nicolas",
                dressCode = "Aube blanche & étole dorée",
                description = "Veillée musicale dès 22h45 suivie de la Messe de la Nuit à 23h30."
            )
        ),
        announcements = listOf(
            Announcement(
                id = "ann-1",
                title = "Répétition générale du Concert aux Chandelles",
                content = "Chers choristes, merci de télécharger et de travailler la partition « Cantique de Jean Racine » avec les guides audio par pupitre avant vendredi soir. Le livret complet PDF est disponible dans l'onglet Partitions.",
                category = "Répétition",
                isPinned = true,
                createdAt = "2026-12-10"
            ),
            Announcement(
                id = "ann-2",
                title = "Nouvelles pistes audio SATB pour Veni Emmanuel",
                content = "Les 5 pistes MP3 (Tutti, Soprano, Alto, Ténor, Basse) ont été associées à la partition. Utilisez le contrôle de vitesse (0.75x) dans le lecteur intégré pour travailler les passages difficiles.",
                category = "Partitions & Audio",
                isPinned = false,
                createdAt = "2026-12-09"
            ),
            Announcement(
                id = "ann-3",
                title = "Accueil des nouveaux choristes sur invitation",
                content = "Les candidats ayant reçu un code d'invitation peuvent activer leur compte dès maintenant depuis l'écran de connexion (onglet « Activer une invitation »).",
                category = "Vie du chœur",
                isPinned = false,
                createdAt = "2026-12-07"
            )
        )
    )
}
