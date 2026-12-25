package io.github.andrexagris.assistentetabuleiro.logica.rpg

import kotlin.random.Random

/**
 * Nomes por cadeia de Markov: cada letra é sorteada entre as que, nos exemplos, vieram depois das [ordem] anteriores. O
 * resultado soa como a lista sem repetir ninguém dela.
 */
class CadeiaNomes(exemplos: List<String>, private val ordem: Int = 3) {
    private val limpos = exemplos.map { it.trim().lowercase() }.filter { it.length >= 2 && it.none { c -> c == INICIO || c == FIM } }.distinct()
    private val conhecidos = limpos.toSet()
    private val menor = limpos.minOfOrNull { it.length }?.coerceAtLeast(4) ?: 0
    private val maior = (limpos.maxOfOrNull { it.length } ?: 0) + 2
    /** Depois de cada trecho de 2 a [ordem] letras, as letras que vieram (repetidas, para valer a frequência). */
    private val depois = HashMap<String, StringBuilder>().also { m ->
        limpos.forEach { n ->
            val t = INICIO.toString().repeat(ordem) + n + FIM
            for (i in ordem until t.length) for (k in 2..ordem) m.getOrPut(t.substring(i - k, i)) { StringBuilder() }.append(t[i])
        }
    }

    val servem get() = limpos.size >= MINIMO

    private fun um(r: Random): String {
        val s = StringBuilder(INICIO.toString().repeat(ordem))
        while (s.length < ordem + maior + 1) {
            // Trecho com uma saída só copia o exemplo inteiro: na maioria das vezes, olha uma letra a menos (nunca menos de
            // duas, para não juntar letras que não combinam).
            var k = ordem
            while (k > 2) {
                val op = depois[s.substring(s.length - k)]
                if (op != null && (op.toSet().size > 1 || r.nextInt(4) == 0)) break
                k--
            }
            val op = depois[s.substring(s.length - k)] ?: return ""
            val c = op[r.nextInt(op.length)]
            if (c == FIM) return s.substring(ordem)
            s.append(c)
        }
        return ""
    }

    /** Até [quantos] nomes novos e diferentes; pode vir menos se os exemplos forem poucos. */
    fun gerar(quantos: Int, r: Random = Random.Default): List<String> {
        if (!servem) return emptyList()
        val saida = LinkedHashSet<String>()
        var tentativas = 0
        while (saida.size < quantos && tentativas++ < quantos * 60) {
            val n = um(r)
            if (n.length in menor..maior && n !in conhecidos && n.any { it in VOGAIS } && !Regex("(.)\\1\\1").containsMatchIn(n)) saida += n
        }
        return saida.map(::maiusculas)
    }

    companion object {
        const val MINIMO = 5
        private const val INICIO = '\u0002'
        private const val FIM = '\u0003'
        private const val VOGAIS = "aeiouyáéíóúâêôãõàü"

        private fun maiusculas(n: String): String {
            val s = StringBuilder(); var inicio = true
            n.forEach { c -> s.append(if (inicio) c.uppercaseChar() else c); inicio = c == ' ' || c == '-' }
            return s.toString()
        }

        /** Uma lista colada: um nome por linha, ou separados por vírgula ou ponto e vírgula. */
        fun lista(texto: String): List<String> = texto.split('\n', ',', ';').map { it.trim() }.filter { it.length in 2..24 }.distinct().take(2000)
    }
}

/** Os estilos que vêm no app. Exemplos escritos para o app; os do Reino são nomes antigos em português. */
enum class EstiloNomes(val nome: String, exemplos: String) {
    Reino("Reino", "Afonso Aldara Aldonça Álvaro Beatriz Bernarda Branca Brites Constança Duarte Elvira Estevão Fernando Filipa Fradique Garcia Gonçalo Guiomar Henrique Heitor Inês Isabel Joana João Leonor Lopo Lourenço Mafalda Martim Mécia Mendo Mor Nuno Paio Pedro Raimundo Ramiro Rodrigo Rui Sancho Sancha Soeiro Tareja Teodora Teresa Urraca Vasco Violante Ximena Gil Egas Diogo Aires Berengária Dulce Fernão Leonel Matilde Tristão Simão"),
    Floresta("Povo da floresta", "Aelindra Vaelith Sylmara Orienel Faelora Ithrien Lunaeth Myrial Thaliel Caelinor Elarian Nimriel Sorelle Ylvane Aerendis Lioren Velaria Isilmae Arannis Eldrien Thessalia Merilin Galaeron Nivelle Saerith Olwenna Halariel Rialen Finarel Ceridwyn Alathea Ivaren Maelis Lirael Taerlin Elowen Sindaril Vianel Aurelin Naerys Quelira Ilyana Evaniel Amariel Selvane Lethiel Orialan Caelith Faerwen Ysariel"),
    Montanha("Povo da montanha", "Borgrim Durnag Thrumbek Kargath Dolgrun Hrogar Baldrek Gromdal Torvik Brunda Helgrid Magnur Dagmora Skaldrin Orgun Bramgar Thorgil Ragnilda Kazgrim Dorrim Grundel Barduk Hildrun Norgrim Balgor Drumna Gorund Ulfgar Durgrid Brokkar Thrandur Morgrun Gildra Hargrim Stordan Bergra Kordun Rurgrim Tordrin Grimda Haldrok Dargun Brandrik Vorgrun Kragnar Odrun Bolgrim Trudgar Hamdrek Garduna"),
    Horda("Horda", "Gruksh Morgash Urzog Skarnak Drozug Braguk Zurgat Grishna Mokdur Kragosh Ulgrath Narzuk Thokka Garzog Hurgash Brokug Shagrut Dargoth Urgna Krulgan Gorzash Rukdush Snagrak Vurgak Marzog Grothak Yagdush Karzug Bashrak Ogruk Zagrosh Drukka Murgol Skurzag Trogdush Hagruk Grazna Ruzgat Korgush Balzug Ghorak Nurgash Azgruk Durgash Krazgor Shurzog Vorgash Lugzag Urkhan Garnuk"),
    Norte("Clãs do norte", "Eirvald Sigruna Halvard Astrilde Torsten Ingmara Ragnvar Solveig Bjornulf Freydis Hakonar Gunhild Leiknir Yrsaldis Orvald Thyra Skeggar Ragnilde Ulfrik Svanhild Eskil Jorunna Kettil Gudrun Arnvid Hallbera Vigdis Snorrek Alfhild Dagfinn Bergljot Sturlaug Ingrun Hroald Asgerda Finnbar Geirmund Thorvald Hjordis Aslak Runolf Sigvard Ylvadis Brynjar Eldgrim Marit Torunn Valgard Steinar Oddvar"),
    Deserto("Reinos do deserto", "Azharim Nadirah Kalimar Zahra Sharifel Omaren Yasirah Tariqan Samirel Jalinda Farouzan Halimar Rashinar Layalin Karimad Zafirah Idrisan Marwaneh Amirel Nasrinde Qadiran Selimar Dalilah Hazimar Ruqaya Faridan Zulmira Basimar Aishara Jamilan Sorayel Khalidar Munirah Tamarez Navidan Shirazel Latifar Habibel Ravinah Sulimar Anahir Zaidan Maysarah Daryanel Farahin Ghazalan Imranel Salwarah Yazmirah Badiran"),
    Sombras("Sombras", "Malazar Vexandra Mordrith Nyxara Sevrath Draelis Umbriel Kaelvoth Ravenna Vorlath Zerith Morvane Belzara Noctiva Thaneros Isvara Drusil Sanguira Velkaroth Lilavra Azmoreth Corvina Xalvador Nerissa Obscaris Tenebra Vladrin Eskarath Malvina Zarovich Hesperia Druvane Ossira Valdrimor Nihara Sorvane Carmesh Ilvaresh Grimalda Vespera Balthren Escarla Morrigar Ravidan Selkara Uzrael Viscera Zoravan Lucretia Noirelle"),
    Lugares("Lugares", "Pedrabranca Valverde Rochedo Montalvo Riofundo Campomaior Vilaflor Carvalhal Serpente Pontevelha Castelmar Fontefria Matagrande Altamira Ribeirada Salgueiral Portoseco Torrelonga Vaudouro Penaforte Lagoaverde Corvalho Moinhal Fonteclara Barrancal Monsanto Ventosa Arvoredo Cinzal Neveiro Brumal Pinhalto Ferralta Aldeamar Covalonga Ermidal Fragosela Granjeiro Almarim Outeirinho Pedregosa Silveiral Trigueira Valongo Vidoeiro Lobeira Murtal Azinhal Bragal Cerdeira"),
    ;

    val exemplos: List<String> = exemplos.split(' ')
}
