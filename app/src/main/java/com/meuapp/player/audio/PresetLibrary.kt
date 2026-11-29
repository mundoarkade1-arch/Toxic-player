package com.meuapp.player.audio

import org.json.JSONArray
import org.json.JSONObject

/**
 * Biblioteca de presets prontos, separada por onde você vai ouvir: carro, fone de ouvido e caixa de som.
 * Todos usam o mesmo formato JSON de importar/exportar do app (chaves iguais às de [AudioFx]), então qualquer um
 * pode ser aplicado, ajustado, salvo em "Meus perfis" ou exportado.
 *
 * Os presets de carro que já existiam continuam em [CarPresets] (não foram mexidos); esta biblioteca só os lista
 * junto com os novos. O que cada ponto usa do motor: EQ paramétrico, corte de graves (HPF), grave virtual,
 * sub-harmônico, limitador só nos graves, grave em mono, compressor, multibanda, contorno (loudness), foco de voz,
 * "ar" nos agudos, largura estéreo, crossfeed, alinhamento de tempo e os efeitos do sistema (Bass Boost e Loudness).
 */
object PresetLibrary {

    enum class Cat(val label: String) {
        CARRO("Carro"), FONE("Fone"), CAIXA("Caixa")
    }

    class Entry(val name: String, val info: String, val json: String)

    // ---------- Montagem do JSON ----------
    private class Fl(val t: String, val f: Double, val g: Double, val q: Double)

    private fun pk(f: Double, g: Double, q: Double = 1.0) = Fl("PEAK", f, g, q)
    private fun ls(f: Double, g: Double, q: Double = 0.7) = Fl("LOW_SHELF", f, g, q)
    private fun hs(f: Double, g: Double, q: Double = 0.7) = Fl("HIGH_SHELF", f, g, q)

    private fun build(
        filters: List<Fl>,
        pre: Double,
        eq: List<Double> = List(10) { 0.0 },
        // compressor
        compOn: Boolean = true, thr: Double = -22.0, ratio: Double = 2.0, att: Double = 30.0, rel: Double = 220.0,
        knee: Double = 10.0, mk: Double = 2.0,
        // limitador
        limThr: Double = -1.0, limRel: Double = 80.0,
        // multibanda (limiares grave, médio, agudo); null = desligado
        mbc: List<Double>? = null, mbcRatio: Double = 2.5,
        // corte de graves (null = desligado)
        hpf: Double? = null,
        // grave virtual, sub-harmônico, limitador de graves, grave em mono: (frequência, valor) ou null
        vb: Pair<Double, Double>? = null,
        sub: Pair<Double, Double>? = null,
        bl: Pair<Double, Double>? = null,
        mono: Double? = null,
        contour: Double = 0.0, focus: Double = 0.0, air: Double = 0.0,
        width: Double = 1.0, cross: Double = 0.0,
        delayL: Double = 0.0, delayR: Double = 0.0,
        // efeitos do sistema (dependem do aparelho)
        bass: Double = 0.0, loud: Double = 0.0, virt: Double = 0.0,
        // nivelador automático: alvo em dB (de -24 a -10; mais perto de -10 = mais alto); null = desligado
        leveler: Double? = null
    ): String {
        val j = JSONObject()
        j.put("toxic", "preset")
        j.put("enabled", true)
        j.put("eq", JSONArray(eq))
        val fa = JSONArray()
        for (f in filters) {
            fa.put(JSONObject().put("t", f.t).put("f", f.f).put("g", f.g).put("q", f.q).put("on", true))
        }
        j.put("filters", fa)
        j.put("eqOn", true); j.put("paramOn", true)
        j.put("pre", pre); j.put("auto", false); j.put("bal", 0.0)
        j.put("width", width); j.put("cross", cross); j.put("loud", loud)
        j.put("compOn", compOn); j.put("thr", thr); j.put("ratio", ratio)
        j.put("att", att); j.put("rel", rel); j.put("knee", knee); j.put("mk", mk); j.put("rms", true)
        j.put("limOn", true); j.put("limThr", limThr); j.put("limRel", limRel)
        if (mbc != null) {
            j.put("mbcOn", true); j.put("mbcRatio", mbcRatio)
            j.put("mbL", mbc[0]); j.put("mbM", mbc[1]); j.put("mbH", mbc[2])
            j.put("mbAtt", 15.0); j.put("mbRel", 150.0); j.put("mbKnee", 8.0); j.put("mbMk", 0.0)
            j.put("mbX1", 200.0); j.put("mbX2", 3000.0)
        } else {
            j.put("mbcOn", false)
        }
        j.put("scHpf", 150.0)
        j.put("bass", bass); j.put("virt", virt)
        j.put("tp", true); j.put("lev", leveler != null); j.put("levT", leveler ?: -16.0); j.put("dith", true)
        j.put("hpfOn", hpf != null); j.put("hpfF", hpf ?: 40.0); j.put("hpfS", 24); j.put("hpfT", "LINKWITZ_RILEY")
        j.put("lpfOn", false); j.put("lpfF", 16000.0); j.put("lpfS", 12); j.put("lpfT", "LINKWITZ_RILEY")
        j.put("vbOn", vb != null); j.put("vbF", vb?.first ?: 60.0); j.put("vbA", vb?.second ?: 0.5)
        j.put("subOn", sub != null); j.put("subF", sub?.first ?: 100.0); j.put("subA", sub?.second ?: 0.5)
        j.put("blOn", bl != null); j.put("blF", bl?.first ?: 120.0); j.put("blC", bl?.second ?: -3.0)
        j.put("dL", delayL); j.put("dR", delayR); j.put("tL", 0.0); j.put("tR", 0.0); j.put("invR", false)
        j.put("monoOn", mono != null); j.put("monoF", mono ?: 100.0)
        j.put("contour", contour); j.put("focus", focus); j.put("air", air)
        return j.toString(2)
    }

    // ---------- CARRO ----------
    private val carroNovos: Map<String, Entry> = listOf(
        Entry(
            "Toxic Carro · Grave Estourado",
            "O mais pesado: grave bem forte e fundo, com grave virtual no máximo, limitador só nos graves e reforço do sistema. Para sentir o carro tremer. Use volume moderado.",
            build(
                filters = listOf(ls(100.0, 10.0), pk(52.0, 7.0, 1.0), pk(80.0, 4.0, 1.3), pk(250.0, -3.0), pk(3200.0, 1.5), hs(10000.0, 2.0)),
                pre = -2.0, thr = -26.0, ratio = 3.5, att = 20.0, rel = 200.0, mk = 6.0, limThr = -0.3, limRel = 60.0,
                mbc = listOf(-30.0, -12.0, -12.0), mbcRatio = 4.0,
                hpf = 30.0, vb = 60.0 to 0.9, bl = 110.0 to -5.0, mono = 90.0,
                contour = 0.35, air = 0.1, bass = 60.0, loud = 8.0, leveler = -11.0
            )
        ),
        Entry(
            "Toxic Carro · Tudo Forte e Equilibrado",
            "Grave, médios e voz fortes ao mesmo tempo, sem um engolir o outro. Para quem gosta de som alto e cheio.",
            build(
                filters = listOf(ls(100.0, 7.0), pk(60.0, 5.0, 1.0), pk(250.0, -2.0), pk(1000.0, 1.5, 0.9), pk(2500.0, 2.5), pk(5000.0, 1.0), hs(10000.0, 2.5)),
                pre = -7.0, thr = -24.0, ratio = 2.5, att = 25.0, rel = 200.0, mk = 4.0, limThr = -0.7,
                hpf = 35.0, vb = 60.0 to 0.65, bl = 120.0 to -3.0, mono = 100.0,
                contour = 0.2, focus = 0.4, air = 0.15, bass = 35.0, loud = 3.0
            )
        ),
        Entry(
            "Toxic Carro · Qualidade Hi-Fi",
            "Som limpo e natural, com grave presente mas sem exagero. Quase sem compressão: ideal para músicas bem gravadas.",
            build(
                filters = listOf(ls(90.0, 3.5), pk(250.0, -1.5), pk(3000.0, 1.0, 0.9), hs(10000.0, 1.5)),
                pre = -3.0, eq = listOf(0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 0.5, 0.5, 0.5, 0.5),
                compOn = false, limThr = -1.0, hpf = 35.0, vb = 60.0 to 0.3, bl = 120.0 to -3.0, mono = 100.0,
                focus = 0.2, air = 0.2
            )
        ),
        Entry(
            "Toxic Carro · Funk e Eletrônica",
            "Bumbo forte e batida marcada: grave de 50 a 90 Hz bem alto e agudos brilhantes. Feito para funk, eletrônica e trap.",
            build(
                filters = listOf(ls(90.0, 8.0), pk(48.0, 6.0, 1.1), pk(75.0, 4.0, 1.4), pk(200.0, -3.0), pk(2500.0, 2.0), pk(6000.0, 1.5), hs(10000.0, 3.0)),
                pre = -8.0, thr = -25.0, ratio = 3.0, att = 15.0, rel = 180.0, mk = 5.0, limThr = -0.6,
                mbc = listOf(-21.0, -24.0, -24.0), mbcRatio = 2.5,
                hpf = 30.0, vb = 58.0 to 0.85, bl = 120.0 to -2.5, mono = 90.0,
                contour = 0.3, air = 0.25, bass = 50.0, loud = 4.0
            )
        ),
        Entry(
            "Toxic Carro · Voz e Sertanejo",
            "Voz e violão bem à frente, com grave redondo. Bom para sertanejo, pagode, MPB e podcasts.",
            build(
                filters = listOf(ls(100.0, 4.0), pk(250.0, -2.5), pk(1200.0, 1.5, 0.9), pk(3000.0, 3.0), pk(7000.0, -1.0, 3.0), hs(10000.0, 2.0)),
                pre = -5.0, thr = -24.0, ratio = 2.2, mk = 3.0, limThr = -1.0,
                hpf = 40.0, vb = 60.0 to 0.4, bl = 120.0 to -3.0, mono = 100.0,
                focus = 0.6, air = 0.15, loud = 2.0
            )
        ),
        Entry(
            "Toxic Carro · Palco do Motorista",
            "Alinha o tempo para o som chegar junto aos seus ouvidos (banco do motorista, lado esquerdo) e deixa a voz no centro do painel. Ajuste o atraso na aba Carro se quiser.",
            build(
                filters = listOf(ls(100.0, 5.0), pk(62.0, 4.0), pk(250.0, -2.0), pk(3200.0, 1.5), hs(10000.0, 1.5)),
                pre = -5.0, thr = -23.0, ratio = 2.0, mk = 3.0, limThr = -1.0,
                hpf = 38.0, vb = 60.0 to 0.5, bl = 120.0 to -3.0, mono = 100.0,
                focus = 0.35, air = 0.1, delayL = 0.6, bass = 25.0
            )
        )
    ).associateBy { it.name }

    private val carroAntigos = mapOf(
        "Toxic Carro · Grave Forte + Voz" to "O seu de sempre: grave forte e vibrante (60 a 100 Hz) com voz e instrumentos bem à frente. Para alto-falante de porta, sem subwoofer.",
        "Toxic Carro · Vibração Máxima" to "Grave bem mais forte e com mais grave virtual, para sentir o carro vibrar. Use com volume moderado.",
        "Toxic Carro · Equilibrado" to "Som natural, com um pouco mais de grave e voz clara. Bom para o dia a dia.",
        "Toxic Carro · Kit 2 Vias" to "Para kit 2 vias (woofer + tweeter): grave firme sem deixar o agudo agressivo.",
        "Toxic Carro · Com Subwoofer" to "Para quando você instalar o subwoofer: corte baixo, sub-harmônico e grave em mono.",
        "Toxic Carro · Volume Baixo" to "Contorno de loudness: mantém grave e brilho quando você ouve baixinho."
    )

    private fun antigo(name: String) = Entry(name, carroAntigos.getValue(name), CarPresets.ALL.getValue(name))
    private fun novo(name: String) = carroNovos.getValue(name)

    val CARRO: List<Entry> = listOf(
        novo("Toxic Carro · Grave Estourado"),
        antigo("Toxic Carro · Grave Forte + Voz"),
        antigo("Toxic Carro · Vibração Máxima"),
        novo("Toxic Carro · Tudo Forte e Equilibrado"),
        antigo("Toxic Carro · Equilibrado"),
        novo("Toxic Carro · Qualidade Hi-Fi"),
        novo("Toxic Carro · Funk e Eletrônica"),
        novo("Toxic Carro · Voz e Sertanejo"),
        novo("Toxic Carro · Palco do Motorista"),
        antigo("Toxic Carro · Kit 2 Vias"),
        antigo("Toxic Carro · Com Subwoofer"),
        antigo("Toxic Carro · Volume Baixo")
    )

    // ---------- FONE DE OUVIDO ----------
    val FONE: List<Entry> = listOf(
        Entry(
            "Toxic Fone · Grave Estourado",
            "O fone treme com o grave: reforço forte de 40 a 90 Hz, grave virtual, sub-harmônico, Bass Boost e volume bem alto. Comece com o volume baixo.",
            build(
                filters = listOf(ls(95.0, 9.0), pk(40.0, 5.0, 1.0), pk(65.0, 5.0, 1.1), pk(250.0, -2.5), pk(4000.0, 1.0), hs(9000.0, 2.0)),
                pre = -2.0, thr = -26.0, ratio = 3.0, att = 20.0, rel = 200.0, mk = 6.0, limThr = -0.3, limRel = 60.0,
                mbc = listOf(-30.0, -12.0, -12.0), mbcRatio = 4.0,
                hpf = 22.0, vb = 55.0 to 0.6, sub = 70.0 to 0.3, bl = 100.0 to -5.0,
                contour = 0.3, width = 1.1, cross = 0.15, bass = 70.0, loud = 8.0, leveler = -11.0
            )
        ),
        Entry(
            "Toxic Fone · Grave Forte + Voz",
            "Grave forte e cheio sem tapar a voz. Um meio-termo bom para ouvir por muito tempo.",
            build(
                filters = listOf(ls(100.0, 6.0), pk(55.0, 3.5, 1.0), pk(250.0, -2.0), pk(3000.0, 2.0), hs(10000.0, 2.0)),
                pre = -6.0, thr = -23.0, ratio = 2.2, mk = 3.0, limThr = -1.0,
                hpf = 22.0, vb = 55.0 to 0.35, focus = 0.3, air = 0.15, cross = 0.2, bass = 40.0, loud = 2.0
            )
        ),
        Entry(
            "Toxic Fone · Tudo Forte e Equilibrado",
            "Grave, médios e agudos fortes na mesma medida. Som grande e animado, sem cansar.",
            build(
                filters = listOf(ls(100.0, 5.0), pk(60.0, 3.0), pk(250.0, -1.5), pk(1000.0, 1.0, 0.9), pk(3000.0, 2.0), pk(5500.0, 1.0), hs(10000.0, 3.0)),
                pre = -6.0, thr = -24.0, ratio = 2.5, mk = 3.0, limThr = -0.8,
                hpf = 22.0, vb = 55.0 to 0.3, contour = 0.15, focus = 0.3, air = 0.25, cross = 0.2, bass = 30.0, loud = 2.0
            )
        ),
        Entry(
            "Toxic Fone · Qualidade Hi-Fi",
            "Som limpo e fiel, grave presente e agudo suave. Sem compressor: para ouvir músicas bem gravadas com fidelidade.",
            build(
                filters = listOf(ls(90.0, 3.0), pk(300.0, -1.0), pk(3000.0, 0.8, 0.9), hs(10000.0, 1.0)),
                pre = -3.0, eq = listOf(0.0, 0.5, 0.0, 0.0, 0.0, 0.0, 0.0, 0.5, 0.5, 0.5),
                compOn = false, limThr = -1.0, hpf = 20.0, air = 0.1, cross = 0.25
            )
        ),
        Entry(
            "Toxic Fone · Vocal Cristalino",
            "Voz bem clara e brilhante, grave leve. Bom para podcast, voz e violão e músicas acústicas.",
            build(
                filters = listOf(ls(100.0, 2.0), pk(250.0, -2.5), pk(1500.0, 1.5, 0.9), pk(3200.0, 3.0), pk(7000.0, -1.0, 3.0), hs(10000.0, 2.5)),
                pre = -5.0, thr = -24.0, ratio = 2.0, mk = 2.0, limThr = -1.0,
                hpf = 30.0, focus = 0.6, air = 0.3, cross = 0.2
            )
        ),
        Entry(
            "Toxic Fone · Funk e Eletrônica",
            "Bumbo forte, grave fundo e agudos brilhantes para funk, trap e eletrônica.",
            build(
                filters = listOf(ls(90.0, 8.0), pk(45.0, 5.0, 1.1), pk(70.0, 4.0, 1.4), pk(200.0, -3.0), pk(2500.0, 2.0), pk(6000.0, 1.5), hs(10000.0, 3.0)),
                pre = -8.5, thr = -25.0, ratio = 3.0, att = 15.0, rel = 180.0, mk = 4.5, limThr = -0.7,
                mbc = listOf(-22.0, -24.0, -24.0), mbcRatio = 2.2,
                hpf = 22.0, vb = 55.0 to 0.55, sub = 70.0 to 0.25,
                contour = 0.3, air = 0.25, cross = 0.1, bass = 60.0, loud = 3.0
            )
        ),
        Entry(
            "Toxic Fone · Espacial 3D",
            "Palco bem aberto: estéreo mais largo e brilho no agudo. Faz o som parecer que vem de fora da cabeça.",
            build(
                filters = listOf(ls(100.0, 4.0), pk(250.0, -2.0), pk(3000.0, 1.5), hs(10000.0, 2.5)),
                pre = -5.0, thr = -24.0, ratio = 2.0, mk = 2.5, limThr = -1.0,
                hpf = 22.0, vb = 55.0 to 0.25, air = 0.3, width = 1.5, bass = 25.0, virt = 40.0
            )
        ),
        Entry(
            "Toxic Fone · Volume Baixo (Noite)",
            "Contorno de loudness para ouvir baixinho sem perder o grave e o brilho. Compressor firme para nada ficar fraco demais.",
            build(
                filters = listOf(ls(100.0, 3.0), pk(250.0, -1.5), pk(3200.0, 1.5), hs(10000.0, 1.0)),
                pre = -3.0, thr = -28.0, ratio = 2.8, att = 20.0, rel = 180.0, mk = 4.0, limThr = -1.0,
                hpf = 25.0, contour = 0.55, focus = 0.2, cross = 0.25
            )
        )
    )

    // ---------- CAIXA DE SOM ----------
    val CAIXA: List<Entry> = listOf(
        Entry(
            "Toxic Caixa · Grave Estourado",
            "Caixinha pequena não entrega grave fundo, então este usa grave virtual no máximo para o ouvido sentir o grave. Corte protege contra chiado.",
            build(
                filters = listOf(ls(130.0, 7.0), pk(90.0, 4.0, 1.2), pk(250.0, -2.0), pk(3500.0, 2.0), hs(10000.0, 2.0)),
                pre = -2.0, thr = -26.0, ratio = 3.5, att = 15.0, rel = 180.0, mk = 6.0, limThr = -0.3, limRel = 60.0,
                mbc = listOf(-30.0, -12.0, -12.0), mbcRatio = 4.0,
                hpf = 55.0, vb = 75.0 to 1.0, bl = 130.0 to -5.0, mono = 120.0,
                contour = 0.3, bass = 60.0, loud = 9.0, leveler = -11.0
            )
        ),
        Entry(
            "Toxic Caixa · Grave Forte + Voz",
            "Grave forte para o tamanho da caixa, com a voz em primeiro plano.",
            build(
                filters = listOf(ls(120.0, 5.5), pk(85.0, 3.0, 1.2), pk(250.0, -2.0), pk(3000.0, 2.5), hs(10000.0, 2.0)),
                pre = -6.0, thr = -24.0, ratio = 3.0, mk = 4.0, limThr = -0.8,
                hpf = 55.0, vb = 70.0 to 0.7, bl = 130.0 to -3.0, mono = 120.0,
                focus = 0.35, air = 0.1, bass = 40.0, loud = 4.0
            )
        ),
        Entry(
            "Toxic Caixa · Tudo Forte e Equilibrado",
            "Grave, médios e voz fortes juntos, sem distorcer a caixa no volume alto.",
            build(
                filters = listOf(ls(120.0, 4.5), pk(90.0, 2.5, 1.2), pk(250.0, -1.5), pk(1200.0, 1.0, 0.9), pk(3000.0, 2.0), hs(10000.0, 2.5)),
                pre = -6.0, thr = -25.0, ratio = 3.0, mk = 4.0, limThr = -0.8,
                hpf = 55.0, vb = 70.0 to 0.55, bl = 130.0 to -3.0, mono = 120.0,
                contour = 0.15, focus = 0.3, air = 0.15, bass = 30.0, loud = 3.0
            )
        ),
        Entry(
            "Toxic Caixa · Qualidade Hi-Fi",
            "Som natural e limpo, com o grave que a caixa aguenta. Quase sem efeitos.",
            build(
                filters = listOf(ls(110.0, 3.0), pk(250.0, -1.0), pk(3000.0, 1.0, 0.9), hs(10000.0, 1.0)),
                pre = -3.0, compOn = false, limThr = -1.0,
                hpf = 50.0, vb = 70.0 to 0.3, mono = 120.0, air = 0.1
            )
        ),
        Entry(
            "Toxic Caixa · Festa",
            "Som alto e animado para festa: grave e agudo realçados, bastante volume sem distorcer.",
            build(
                filters = listOf(ls(110.0, 6.0), pk(80.0, 3.5, 1.2), pk(300.0, -3.0), pk(3500.0, 2.0), pk(6500.0, 1.5), hs(10000.0, 3.0)),
                pre = -8.0, thr = -27.0, ratio = 4.0, att = 12.0, rel = 160.0, mk = 6.0, limThr = -0.5,
                mbc = listOf(-22.0, -25.0, -25.0), mbcRatio = 3.0,
                hpf = 55.0, vb = 72.0 to 0.85, bl = 130.0 to -2.5, mono = 120.0,
                contour = 0.4, air = 0.2, width = 1.3, bass = 50.0, loud = 6.0
            )
        ),
        Entry(
            "Toxic Caixa · Voz Clara",
            "Voz e fala bem claras, grave moderado. Bom para podcast, aula e músicas acústicas.",
            build(
                filters = listOf(ls(120.0, 2.0), pk(250.0, -3.0), pk(1500.0, 1.5, 0.9), pk(3200.0, 3.0), pk(7000.0, -1.0, 3.0), hs(10000.0, 1.5)),
                pre = -5.0, thr = -24.0, ratio = 2.5, mk = 3.0, limThr = -1.0,
                hpf = 65.0, vb = 70.0 to 0.3, focus = 0.6, air = 0.1, loud = 3.0
            )
        ),
        Entry(
            "Toxic Caixa · Ambiente Espacial",
            "Abre o som para a caixa parecer maior, com estéreo mais largo. Bom em sala ou quarto.",
            build(
                filters = listOf(ls(110.0, 4.0), pk(250.0, -2.0), pk(3200.0, 1.5), hs(10000.0, 2.0)),
                pre = -5.0, thr = -24.0, ratio = 2.5, mk = 3.0, limThr = -1.0,
                hpf = 55.0, vb = 70.0 to 0.5, mono = 120.0, air = 0.2, width = 1.6, bass = 30.0, loud = 3.0
            )
        ),
        Entry(
            "Toxic Caixa · Volume Baixo",
            "Contorno de loudness para ouvir baixinho sem perder grave e brilho.",
            build(
                filters = listOf(ls(110.0, 3.0), pk(250.0, -1.5), pk(3200.0, 1.5), hs(10000.0, 1.0)),
                pre = -3.0, thr = -28.0, ratio = 3.0, att = 20.0, rel = 180.0, mk = 4.0, limThr = -1.0,
                hpf = 55.0, vb = 70.0 to 0.5, mono = 120.0, contour = 0.55, focus = 0.2
            )
        )
    )

    fun byCat(c: Cat): List<Entry> = when (c) {
        Cat.CARRO -> CARRO
        Cat.FONE -> FONE
        Cat.CAIXA -> CAIXA
    }

    val ALL: List<Entry> = CARRO + FONE + CAIXA

    /** JSON de um preset da biblioteca pelo nome, ou null se não existir. */
    fun json(name: String): String? = ALL.firstOrNull { it.name == name }?.json
}
