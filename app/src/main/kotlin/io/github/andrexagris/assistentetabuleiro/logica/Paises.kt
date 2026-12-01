package io.github.andrexagris.assistentetabuleiro.logica

/** Continentes do filtro do sorteio de país. */
enum class Continente(val nome: String) {
    Africa("África"), AmericaNorte("América do Norte e Central"), AmericaSul("América do Sul"), Asia("Ásia"), Europa("Europa"), Oceania("Oceania"),
}

/** País com código ISO 3166-1 alfa-2 (dá a bandeira em emoji) e nome em português do Brasil. */
data class Pais(val codigo: String, val nome: String, val continente: Continente) {
    /** Bandeira: os dois indicadores regionais do código (o Android desenha a bandeira). */
    val bandeira: String get() = codigo.uppercase().map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

/** Os 193 membros da ONU, mais Vaticano e Palestina (observadores). */
object Paises {
    private const val DADOS = """
AF|Afeganistão|Asia
ZA|África do Sul|Africa
AL|Albânia|Europa
DE|Alemanha|Europa
AD|Andorra|Europa
AO|Angola|Africa
AG|Antígua e Barbuda|AmericaNorte
SA|Arábia Saudita|Asia
DZ|Argélia|Africa
AR|Argentina|AmericaSul
AM|Armênia|Asia
AU|Austrália|Oceania
AT|Áustria|Europa
AZ|Azerbaijão|Asia
BS|Bahamas|AmericaNorte
BD|Bangladesh|Asia
BB|Barbados|AmericaNorte
BH|Bahrein|Asia
BE|Bélgica|Europa
BZ|Belize|AmericaNorte
BJ|Benin|Africa
BY|Bielorrússia|Europa
BO|Bolívia|AmericaSul
BA|Bósnia e Herzegovina|Europa
BW|Botsuana|Africa
BR|Brasil|AmericaSul
BN|Brunei|Asia
BG|Bulgária|Europa
BF|Burkina Faso|Africa
BI|Burundi|Africa
BT|Butão|Asia
CV|Cabo Verde|Africa
CM|Camarões|Africa
KH|Camboja|Asia
CA|Canadá|AmericaNorte
QA|Catar|Asia
KZ|Cazaquistão|Asia
TD|Chade|Africa
CL|Chile|AmericaSul
CN|China|Asia
CY|Chipre|Europa
CO|Colômbia|AmericaSul
KM|Comores|Africa
CG|Congo|Africa
KP|Coreia do Norte|Asia
KR|Coreia do Sul|Asia
CI|Costa do Marfim|Africa
CR|Costa Rica|AmericaNorte
HR|Croácia|Europa
CU|Cuba|AmericaNorte
DK|Dinamarca|Europa
DJ|Djibuti|Africa
DM|Dominica|AmericaNorte
EG|Egito|Africa
SV|El Salvador|AmericaNorte
AE|Emirados Árabes Unidos|Asia
EC|Equador|AmericaSul
ER|Eritreia|Africa
SK|Eslováquia|Europa
SI|Eslovênia|Europa
ES|Espanha|Europa
US|Estados Unidos|AmericaNorte
EE|Estônia|Europa
SZ|Essuatíni|Africa
ET|Etiópia|Africa
FJ|Fiji|Oceania
PH|Filipinas|Asia
FI|Finlândia|Europa
FR|França|Europa
GA|Gabão|Africa
GM|Gâmbia|Africa
GH|Gana|Africa
GE|Geórgia|Asia
GD|Granada|AmericaNorte
GR|Grécia|Europa
GT|Guatemala|AmericaNorte
GY|Guiana|AmericaSul
GN|Guiné|Africa
GQ|Guiné Equatorial|Africa
GW|Guiné-Bissau|Africa
HT|Haiti|AmericaNorte
HN|Honduras|AmericaNorte
HU|Hungria|Europa
YE|Iêmen|Asia
MH|Ilhas Marshall|Oceania
SB|Ilhas Salomão|Oceania
IN|Índia|Asia
ID|Indonésia|Asia
IR|Irã|Asia
IQ|Iraque|Asia
IE|Irlanda|Europa
IS|Islândia|Europa
IL|Israel|Asia
IT|Itália|Europa
JM|Jamaica|AmericaNorte
JP|Japão|Asia
JO|Jordânia|Asia
KI|Kiribati|Oceania
KW|Kuwait|Asia
LA|Laos|Asia
LS|Lesoto|Africa
LV|Letônia|Europa
LB|Líbano|Asia
LR|Libéria|Africa
LY|Líbia|Africa
LI|Liechtenstein|Europa
LT|Lituânia|Europa
LU|Luxemburgo|Europa
MK|Macedônia do Norte|Europa
MG|Madagascar|Africa
MY|Malásia|Asia
MW|Malawi|Africa
MV|Maldivas|Asia
ML|Mali|Africa
MT|Malta|Europa
MA|Marrocos|Africa
MU|Maurício|Africa
MR|Mauritânia|Africa
MX|México|AmericaNorte
MM|Mianmar|Asia
FM|Micronésia|Oceania
MZ|Moçambique|Africa
MD|Moldávia|Europa
MC|Mônaco|Europa
MN|Mongólia|Asia
ME|Montenegro|Europa
NA|Namíbia|Africa
NR|Nauru|Oceania
NP|Nepal|Asia
NI|Nicarágua|AmericaNorte
NE|Níger|Africa
NG|Nigéria|Africa
NO|Noruega|Europa
NZ|Nova Zelândia|Oceania
OM|Omã|Asia
NL|Países Baixos|Europa
PW|Palau|Oceania
PS|Palestina|Asia
PA|Panamá|AmericaNorte
PG|Papua-Nova Guiné|Oceania
PK|Paquistão|Asia
PY|Paraguai|AmericaSul
PE|Peru|AmericaSul
PL|Polônia|Europa
PT|Portugal|Europa
KE|Quênia|Africa
KG|Quirguistão|Asia
GB|Reino Unido|Europa
CF|República Centro-Africana|Africa
CD|República Democrática do Congo|Africa
DO|República Dominicana|AmericaNorte
CZ|República Tcheca|Europa
RO|Romênia|Europa
RW|Ruanda|Africa
RU|Rússia|Europa
WS|Samoa|Oceania
SM|San Marino|Europa
LC|Santa Lúcia|AmericaNorte
KN|São Cristóvão e Névis|AmericaNorte
ST|São Tomé e Príncipe|Africa
VC|São Vicente e Granadinas|AmericaNorte
SC|Seicheles|Africa
SN|Senegal|Africa
SL|Serra Leoa|Africa
RS|Sérvia|Europa
SG|Singapura|Asia
SY|Síria|Asia
SO|Somália|Africa
LK|Sri Lanka|Asia
SD|Sudão|Africa
SS|Sudão do Sul|Africa
SE|Suécia|Europa
CH|Suíça|Europa
SR|Suriname|AmericaSul
TH|Tailândia|Asia
TJ|Tajiquistão|Asia
TZ|Tanzânia|Africa
TL|Timor-Leste|Asia
TG|Togo|Africa
TO|Tonga|Oceania
TT|Trinidad e Tobago|AmericaNorte
TN|Tunísia|Africa
TM|Turcomenistão|Asia
TR|Turquia|Asia
TV|Tuvalu|Oceania
UA|Ucrânia|Europa
UG|Uganda|Africa
UY|Uruguai|AmericaSul
UZ|Uzbequistão|Asia
VU|Vanuatu|Oceania
VA|Vaticano|Europa
VE|Venezuela|AmericaSul
VN|Vietnã|Asia
ZM|Zâmbia|Africa
ZW|Zimbábue|Africa
"""

    val todos: List<Pais> by lazy {
        DADOS.trim().lines().map { l -> val (c, n, k) = l.split("|"); Pais(c, n, Continente.valueOf(k)) }
    }
}
