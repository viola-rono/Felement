package com.telefam.company.core

import java.util.Locale

data class CountryItem(
    val isoCode: String,
    val name: String,
    val dialCode: String
) {
    val flagEmoji: String
        get() {
            if (isoCode.length != 2) return ""
            val first = Character.codePointAt(isoCode.uppercase(Locale.ROOT), 0) - 0x41 + 0x1F1E6
            val second = Character.codePointAt(isoCode.uppercase(Locale.ROOT), 1) - 0x41 + 0x1F1E6
            return String(Character.toChars(first)) + String(Character.toChars(second))
        }
}

object CountryCatalog {
    val defaultKenya = CountryItem("KE", "Kenya", "+254")

    val all: List<CountryItem> = listOf(
        CountryItem("AF", "Afghanistan", "+93"), CountryItem("AL", "Albania", "+355"),
        CountryItem("DZ", "Algeria", "+213"), CountryItem("AS", "American Samoa", "+1684"),
        CountryItem("AD", "Andorra", "+376"), CountryItem("AO", "Angola", "+244"),
        CountryItem("AI", "Anguilla", "+1264"), CountryItem("AG", "Antigua and Barbuda", "+1268"),
        CountryItem("AR", "Argentina", "+54"), CountryItem("AM", "Armenia", "+374"),
        CountryItem("AW", "Aruba", "+297"), CountryItem("AU", "Australia", "+61"),
        CountryItem("AT", "Austria", "+43"), CountryItem("AZ", "Azerbaijan", "+994"),
        CountryItem("BS", "Bahamas", "+1242"), CountryItem("BH", "Bahrain", "+973"),
        CountryItem("BD", "Bangladesh", "+880"), CountryItem("BB", "Barbados", "+1246"),
        CountryItem("BY", "Belarus", "+375"), CountryItem("BE", "Belgium", "+32"),
        CountryItem("BZ", "Belize", "+501"), CountryItem("BJ", "Benin", "+229"),
        CountryItem("BM", "Bermuda", "+1441"), CountryItem("BT", "Bhutan", "+975"),
        CountryItem("BO", "Bolivia", "+591"), CountryItem("BA", "Bosnia and Herzegovina", "+387"),
        CountryItem("BW", "Botswana", "+267"), CountryItem("BR", "Brazil", "+55"),
        CountryItem("BN", "Brunei", "+673"), CountryItem("BG", "Bulgaria", "+359"),
        CountryItem("BF", "Burkina Faso", "+226"), CountryItem("BI", "Burundi", "+257"),
        CountryItem("KH", "Cambodia", "+855"), CountryItem("CM", "Cameroon", "+237"),
        CountryItem("CA", "Canada", "+1"), CountryItem("CV", "Cape Verde", "+238"),
        CountryItem("KY", "Cayman Islands", "+1345"), CountryItem("CF", "Central African Republic", "+236"),
        CountryItem("TD", "Chad", "+235"), CountryItem("CL", "Chile", "+56"),
        CountryItem("CN", "China", "+86"), CountryItem("CO", "Colombia", "+57"),
        CountryItem("KM", "Comoros", "+269"), CountryItem("CG", "Congo", "+242"),
        CountryItem("CD", "Congo (DRC)", "+243"), CountryItem("CR", "Costa Rica", "+506"),
        CountryItem("CI", "Côte d'Ivoire", "+225"), CountryItem("HR", "Croatia", "+385"),
        CountryItem("CU", "Cuba", "+53"), CountryItem("CY", "Cyprus", "+357"),
        CountryItem("CZ", "Czechia", "+420"), CountryItem("DK", "Denmark", "+45"),
        CountryItem("DJ", "Djibouti", "+253"), CountryItem("DM", "Dominica", "+1767"),
        CountryItem("DO", "Dominican Republic", "+1809"), CountryItem("EC", "Ecuador", "+593"),
        CountryItem("EG", "Egypt", "+20"), CountryItem("SV", "El Salvador", "+503"),
        CountryItem("GQ", "Equatorial Guinea", "+240"), CountryItem("ER", "Eritrea", "+291"),
        CountryItem("EE", "Estonia", "+372"), CountryItem("SZ", "Eswatini", "+268"),
        CountryItem("ET", "Ethiopia", "+251"), CountryItem("FJ", "Fiji", "+679"),
        CountryItem("FI", "Finland", "+358"), CountryItem("FR", "France", "+33"),
        CountryItem("GA", "Gabon", "+241"), CountryItem("GM", "Gambia", "+220"),
        CountryItem("GE", "Georgia", "+995"), CountryItem("DE", "Germany", "+49"),
        CountryItem("GH", "Ghana", "+233"), CountryItem("GR", "Greece", "+30"),
        CountryItem("GD", "Grenada", "+1473"), CountryItem("GT", "Guatemala", "+502"),
        CountryItem("GN", "Guinea", "+224"), CountryItem("GW", "Guinea-Bissau", "+245"),
        CountryItem("GY", "Guyana", "+592"), CountryItem("HT", "Haiti", "+509"),
        CountryItem("HN", "Honduras", "+504"), CountryItem("HK", "Hong Kong", "+852"),
        CountryItem("HU", "Hungary", "+36"), CountryItem("IS", "Iceland", "+354"),
        CountryItem("IN", "India", "+91"), CountryItem("ID", "Indonesia", "+62"),
        CountryItem("IR", "Iran", "+98"), CountryItem("IQ", "Iraq", "+964"),
        CountryItem("IE", "Ireland", "+353"), CountryItem("IL", "Israel", "+972"),
        CountryItem("IT", "Italy", "+39"), CountryItem("JM", "Jamaica", "+1876"),
        CountryItem("JP", "Japan", "+81"), CountryItem("JO", "Jordan", "+962"),
        CountryItem("KZ", "Kazakhstan", "+7"), defaultKenya,
        CountryItem("KI", "Kiribati", "+686"), CountryItem("KW", "Kuwait", "+965"),
        CountryItem("KG", "Kyrgyzstan", "+996"), CountryItem("LA", "Laos", "+856"),
        CountryItem("LV", "Latvia", "+371"), CountryItem("LB", "Lebanon", "+961"),
        CountryItem("LS", "Lesotho", "+266"), CountryItem("LR", "Liberia", "+231"),
        CountryItem("LY", "Libya", "+218"), CountryItem("LI", "Liechtenstein", "+423"),
        CountryItem("LT", "Lithuania", "+370"), CountryItem("LU", "Luxembourg", "+352"),
        CountryItem("MO", "Macao", "+853"), CountryItem("MG", "Madagascar", "+261"),
        CountryItem("MW", "Malawi", "+265"), CountryItem("MY", "Malaysia", "+60"),
        CountryItem("MV", "Maldives", "+960"), CountryItem("ML", "Mali", "+223"),
        CountryItem("MT", "Malta", "+356"), CountryItem("MR", "Mauritania", "+222"),
        CountryItem("MU", "Mauritius", "+230"), CountryItem("MX", "Mexico", "+52"),
        CountryItem("MD", "Moldova", "+373"), CountryItem("MC", "Monaco", "+377"),
        CountryItem("MN", "Mongolia", "+976"), CountryItem("ME", "Montenegro", "+382"),
        CountryItem("MA", "Morocco", "+212"), CountryItem("MZ", "Mozambique", "+258"),
        CountryItem("MM", "Myanmar", "+95"), CountryItem("NA", "Namibia", "+264"),
        CountryItem("NR", "Nauru", "+674"), CountryItem("NP", "Nepal", "+977"),
        CountryItem("NL", "Netherlands", "+31"), CountryItem("NZ", "New Zealand", "+64"),
        CountryItem("NI", "Nicaragua", "+505"), CountryItem("NE", "Niger", "+227"),
        CountryItem("NG", "Nigeria", "+234"), CountryItem("MK", "North Macedonia", "+389"),
        CountryItem("NO", "Norway", "+47"), CountryItem("OM", "Oman", "+968"),
        CountryItem("PK", "Pakistan", "+92"), CountryItem("PA", "Panama", "+507"),
        CountryItem("PG", "Papua New Guinea", "+675"), CountryItem("PY", "Paraguay", "+595"),
        CountryItem("PE", "Peru", "+51"), CountryItem("PH", "Philippines", "+63"),
        CountryItem("PL", "Poland", "+48"), CountryItem("PT", "Portugal", "+351"),
        CountryItem("PR", "Puerto Rico", "+1787"), CountryItem("QA", "Qatar", "+974"),
        CountryItem("RO", "Romania", "+40"), CountryItem("RU", "Russia", "+7"),
        CountryItem("RW", "Rwanda", "+250"), CountryItem("WS", "Samoa", "+685"),
        CountryItem("SA", "Saudi Arabia", "+966"), CountryItem("SN", "Senegal", "+221"),
        CountryItem("RS", "Serbia", "+381"), CountryItem("SC", "Seychelles", "+248"),
        CountryItem("SL", "Sierra Leone", "+232"), CountryItem("SG", "Singapore", "+65"),
        CountryItem("SK", "Slovakia", "+421"), CountryItem("SI", "Slovenia", "+386"),
        CountryItem("SB", "Solomon Islands", "+677"), CountryItem("SO", "Somalia", "+252"),
        CountryItem("ZA", "South Africa", "+27"), CountryItem("KR", "South Korea", "+82"),
        CountryItem("SS", "South Sudan", "+211"), CountryItem("ES", "Spain", "+34"),
        CountryItem("LK", "Sri Lanka", "+94"), CountryItem("SD", "Sudan", "+249"),
        CountryItem("SR", "Suriname", "+597"), CountryItem("SE", "Sweden", "+46"),
        CountryItem("CH", "Switzerland", "+41"), CountryItem("SY", "Syria", "+963"),
        CountryItem("TW", "Taiwan", "+886"), CountryItem("TJ", "Tajikistan", "+992"),
        CountryItem("TZ", "Tanzania", "+255"), CountryItem("TH", "Thailand", "+66"),
        CountryItem("TG", "Togo", "+228"), CountryItem("TO", "Tonga", "+676"),
        CountryItem("TT", "Trinidad and Tobago", "+1868"), CountryItem("TN", "Tunisia", "+216"),
        CountryItem("TR", "Turkey", "+90"), CountryItem("TM", "Turkmenistan", "+993"),
        CountryItem("UG", "Uganda", "+256"), CountryItem("UA", "Ukraine", "+380"),
        CountryItem("AE", "United Arab Emirates", "+971"), CountryItem("GB", "United Kingdom", "+44"),
        CountryItem("US", "United States", "+1"), CountryItem("UY", "Uruguay", "+598"),
        CountryItem("UZ", "Uzbekistan", "+998"), CountryItem("VU", "Vanuatu", "+678"),
        CountryItem("VE", "Venezuela", "+58"), CountryItem("VN", "Vietnam", "+84"),
        CountryItem("YE", "Yemen", "+967"), CountryItem("ZM", "Zambia", "+260"),
        CountryItem("ZW", "Zimbabwe", "+263")
    ).sortedBy { it.name }

    fun search(query: String): List<CountryItem> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return all
        return all.filter {
            it.name.lowercase(Locale.ROOT).contains(q) ||
                it.isoCode.lowercase(Locale.ROOT).contains(q) ||
                it.dialCode.contains(q)
        }
    }
}
