package com.meuapp.player.cloud

import org.junit.Assert.assertEquals
import org.junit.Test

class GenreArtTest {
    @Test fun knownGenres() {
        assertEquals("🎸", GenreArt.emojiFor("Rock"))
        assertEquals("🤠", GenreArt.emojiFor("Sertanejo"))
        assertEquals("🎤", GenreArt.emojiFor("Rap"))
        assertEquals("🧢", GenreArt.emojiFor("Hip Hop"))
        assertEquals("🌟", GenreArt.emojiFor("Pop"))
        assertEquals("🔊", GenreArt.emojiFor("Funk"))
        assertEquals("🎷", GenreArt.emojiFor("Soul"))
        assertEquals("💃", GenreArt.emojiFor("Dance"))
        assertEquals("🌀", GenreArt.emojiFor("Alternativo"))
    }

    @Test fun accentsAndSlashes() {
        assertEquals("🥁", GenreArt.emojiFor("Axé/Forró"))
        assertEquals("🍻", GenreArt.emojiFor("Samba/Pagode"))
        assertEquals("🎛️", GenreArt.emojiFor("Eletrônica"))
        assertEquals("🎛️", GenreArt.emojiFor("Electro"))
    }

    @Test fun wholeWordsOnly() {
        // "trap" é rap, mas "strapless" não é; "pop" não pode ser achado dentro de "popular".
        assertEquals("🎤", GenreArt.emojiFor("Trap"))
        assertEquals(GenreArt.DEFAULT, GenreArt.emojiFor("Strapless"))
        assertEquals(GenreArt.DEFAULT, GenreArt.emojiFor("Popular"))
    }

    @Test fun unknownAndBlank() {
        assertEquals(GenreArt.DEFAULT, GenreArt.emojiFor(""))
        assertEquals(GenreArt.DEFAULT, GenreArt.emojiFor("Xyz"))
    }

    @Test fun mixes() {
        assertEquals("🎧", GenreArt.mixEmoji("Mix do dia"))
        assertEquals("🔭", GenreArt.mixEmoji("Descubra"))
        assertEquals("🌅", GenreArt.mixEmoji("Sua manhã"))
        assertEquals("🌙", GenreArt.mixEmoji("Sua noite"))
        assertEquals("🎸", GenreArt.mixEmoji("Mix Rock"))
        assertEquals("🎤", GenreArt.mixEmoji("Só Charlie Brown Jr."))
        assertEquals(GenreArt.DEFAULT, GenreArt.mixEmoji("Outra coisa"))
    }
}
