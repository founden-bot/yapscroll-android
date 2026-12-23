"""The Google Play page in every language, checked against Play's lengths: python3 store/listing.py writes listing.json."""
import json, pathlib
from floating import F
T = "YapScroll: "
L = {
"en-US": ("Voice Teleprompter", "Your script sits under the camera and follows your voice while you record.",
"""Look into the lens and just talk. YapScroll puts your script right under the camera and moves it with your voice while you film.

IT FOLLOWS YOUR VOICE
Read, and the words move with you. Pause, and they wait. Skip a line or say it your own way, and the script finds you again. No speed to set and no remote.

ON YOUR PHONE, NOT IN A CLOUD
Your voice is recognized on the phone itself. No sound and no words are sent anywhere. The speech files are fetched once, then it works without a connection.
It follows you in English, Spanish, Portuguese, French, German, Italian, Dutch, Swedish, Turkish, Russian, Arabic, Hebrew, Japanese, Korean, Chinese, Thai, Vietnamese and Indonesian. In any other language the text moves at your speed while you speak and waits when you pause.

RECORD WHILE YOU READ
Film with the front or the back camera. The text is never in the video, and there is no watermark. Every take is saved on your phone. Film upright or sideways: the text always stays next to the lens.

BRING YOUR SCRIPT
Write it, paste it, or open a Word, PowerPoint, OpenDocument, RTF or text file. PowerPoint files bring their speaker notes. You can also share a text to YapScroll from another app.

SET IT UP YOUR WAY
Text size, speed in words per minute, a countdown, and mirrored text for a glass teleprompter.

FREE, OR WITHOUT LIMITS
Practice and fixed-speed takes are free, as many as you like. Three takes a week with Follow voice are free too. YapScroll Pro makes Follow voice unlimited: monthly, yearly or one payment for good.
No account and no ads."""),
"de-DE": ("Teleprompter", "Dein Skript steht unter der Kamera und folgt beim Filmen deiner Stimme.",
"""Schau in die Kamera und rede einfach. YapScroll zeigt dein Skript direkt unter der Linse und bewegt es mit deiner Stimme, während du filmst.

DER TEXT FOLGT DEINER STIMME
Du liest, und die Wörter laufen mit. Du machst eine Pause, und sie warten. Du überspringst eine Zeile oder sagst es anders, und das Skript findet dich wieder. Kein Tempo einstellen, keine Fernbedienung.

AUF DEINEM HANDY, NICHT IN EINER CLOUD
Deine Stimme wird auf dem Handy selbst erkannt. Kein Ton und kein Wort werden verschickt. Die Sprachdateien werden einmal geladen, danach geht es ohne Verbindung.
Es folgt dir auf Deutsch, Englisch, Spanisch, Portugiesisch, Französisch, Italienisch, Niederländisch, Schwedisch, Türkisch, Russisch, Arabisch, Hebräisch, Japanisch, Koreanisch, Chinesisch, Thailändisch, Vietnamesisch und Indonesisch. In jeder anderen Sprache läuft der Text in deinem Tempo, während du sprichst, und wartet, wenn du pausierst.

FILMEN, WÄHREND DU LIEST
Mit der Front- oder der Rückkamera. Der Text ist nie im Video, und es gibt kein Wasserzeichen. Jede Aufnahme wird auf deinem Handy gespeichert. Im Hoch- oder Querformat: Der Text steht immer direkt neben der Linse.

BRING DEIN SKRIPT MIT
Schreiben, einfügen oder eine Word-, PowerPoint-, OpenDocument-, RTF- oder Textdatei öffnen. PowerPoint bringt die Notizen mit. Du kannst auch Text aus einer anderen App an YapScroll teilen.

SO, WIE DU LIEST
Textgröße, Tempo in Wörtern pro Minute, Countdown und gespiegelter Text für einen Teleprompter mit Glas.

GRATIS, ODER OHNE GRENZE
Üben und Aufnahmen mit festem Tempo sind gratis, so oft du willst. Drei Aufnahmen pro Woche mit „Stimme folgen“ sind es auch. YapScroll Pro hebt die Grenze auf: monatlich, jährlich oder mit einer einmaligen Zahlung.
Kein Konto, keine Werbung."""),
"fr-FR": ("Prompteur", "Votre texte se place sous la caméra et suit votre voix pendant que vous filmez.",
"""Regardez l’objectif et parlez, tout simplement. YapScroll place votre texte juste sous la caméra et le fait avancer avec votre voix pendant que vous filmez.

IL SUIT VOTRE VOIX
Vous lisez, les mots avancent avec vous. Vous faites une pause, ils attendent. Vous sautez une ligne ou vous le dites autrement, le texte vous retrouve. Aucune vitesse à régler, aucune télécommande.

SUR VOTRE TÉLÉPHONE, PAS DANS UN CLOUD
Votre voix est reconnue sur le téléphone lui-même. Aucun son et aucun mot ne sont envoyés. Les fichiers vocaux se téléchargent une fois, puis tout marche sans connexion.
Il vous suit en français, anglais, espagnol, portugais, allemand, italien, néerlandais, suédois, turc, russe, arabe, hébreu, japonais, coréen, chinois, thaï, vietnamien et indonésien. Dans toute autre langue, le texte avance à votre rythme quand vous parlez et attend quand vous vous taisez.

FILMEZ EN LISANT
Avec la caméra avant ou arrière. Le texte n’est jamais dans la vidéo, et il n’y a pas de filigrane. Chaque prise est enregistrée sur votre téléphone. À la verticale ou à l’horizontale, le texte reste toujours près de l’objectif.

APPORTEZ VOTRE TEXTE
Écrivez, collez, ou ouvrez un fichier Word, PowerPoint, OpenDocument, RTF ou texte. PowerPoint apporte ses commentaires. Vous pouvez aussi partager un texte vers YapScroll depuis une autre app.

RÉGLEZ-LE À VOTRE FAÇON
Taille du texte, vitesse en mots par minute, compte à rebours, et texte en miroir pour un prompteur à vitre.

GRATUIT, OU SANS LIMITE
S’entraîner et filmer à vitesse fixe sont gratuits, autant que vous voulez. Trois prises par semaine avec « Suivre la voix » le sont aussi. YapScroll Pro enlève la limite : au mois, à l’année ou en un seul paiement.
Pas de compte, pas de publicité."""),
"es-ES": ("Teleprompter", "Tu guion se coloca bajo la cámara y sigue tu voz mientras grabas.",
"""Mira al objetivo y habla sin más. YapScroll pone tu guion justo debajo de la cámara y lo mueve con tu voz mientras grabas.

SIGUE TU VOZ
Lees, y las palabras avanzan contigo. Haces una pausa, y esperan. Te saltas una línea o lo dices a tu manera, y el guion te encuentra. Sin ajustar la velocidad y sin mando.

EN TU TELÉFONO, NO EN UNA NUBE
Tu voz se reconoce en el propio teléfono. No se envía ningún sonido ni ninguna palabra. Los archivos de voz se descargan una vez y después funciona sin conexión.
Te sigue en español, inglés, portugués, francés, alemán, italiano, neerlandés, sueco, turco, ruso, árabe, hebreo, japonés, coreano, chino, tailandés, vietnamita e indonesio. En cualquier otro idioma el texto avanza a tu ritmo mientras hablas y espera cuando callas.

GRABA MIENTRAS LEES
Con la cámara frontal o la trasera. El texto nunca sale en el vídeo y no hay marca de agua. Cada toma se guarda en tu teléfono. En vertical o en horizontal, el texto siempre queda junto al objetivo.

TRAE TU GUION
Escríbelo, pégalo o abre un archivo de Word, PowerPoint, OpenDocument, RTF o texto. PowerPoint trae sus notas. También puedes compartir un texto con YapScroll desde otra aplicación.

AJÚSTALO A TU FORMA DE LEER
Tamaño del texto, velocidad en palabras por minuto, cuenta atrás y texto en espejo para un teleprompter de cristal.

GRATIS, O SIN LÍMITES
Practicar y grabar a velocidad fija es gratis, tantas veces como quieras. También lo son tres tomas por semana con «Seguir voz». YapScroll Pro quita el límite: al mes, al año o con un solo pago.
Sin cuenta y sin anuncios."""),
"it-IT": ("Teleprompter", "Il tuo testo sta sotto la fotocamera e segue la tua voce mentre registri.",
"""Guarda l’obiettivo e parla. YapScroll mette il tuo testo proprio sotto la fotocamera e lo muove con la tua voce mentre registri.

SEGUE LA TUA VOCE
Leggi, e le parole avanzano con te. Fai una pausa, e aspettano. Salti una riga o lo dici a modo tuo, e il testo ti ritrova. Nessuna velocità da impostare, nessun telecomando.

SUL TUO TELEFONO, NON IN UN CLOUD
La tua voce viene riconosciuta sul telefono stesso. Nessun suono e nessuna parola vengono inviati. I file vocali si scaricano una volta, poi funziona senza connessione.
Ti segue in italiano, inglese, spagnolo, portoghese, francese, tedesco, olandese, svedese, turco, russo, arabo, ebraico, giapponese, coreano, cinese, thailandese, vietnamita e indonesiano. In ogni altra lingua il testo avanza al tuo ritmo mentre parli e aspetta quando fai una pausa.

REGISTRA MENTRE LEGGI
Con la fotocamera anteriore o posteriore. Il testo non compare mai nel video e non c’è nessuna filigrana. Ogni ripresa è salvata sul tuo telefono. In verticale o in orizzontale, il testo resta sempre vicino all’obiettivo.

PORTA IL TUO TESTO
Scrivilo, incollalo o apri un file Word, PowerPoint, OpenDocument, RTF o di testo. PowerPoint porta con sé le note. Puoi anche condividere un testo con YapScroll da un’altra app.

COME PIACE A TE
Dimensione del testo, velocità in parole al minuto, conto alla rovescia e testo a specchio per un gobbo con vetro.

GRATIS, O SENZA LIMITI
Provare e registrare a velocità fissa è gratis, quante volte vuoi. Lo sono anche tre riprese a settimana con «Segui voce». YapScroll Pro toglie il limite: al mese, all’anno o con un solo pagamento.
Nessun account, nessuna pubblicità."""),
"pt-BR": ("Teleprompter", "Seu roteiro fica embaixo da câmera e acompanha a sua voz enquanto você grava.",
"""Olhe para a lente e fale. O YapScroll coloca o seu roteiro logo abaixo da câmera e o move com a sua voz enquanto você grava.

ACOMPANHA A SUA VOZ
Você lê, e as palavras andam junto. Você faz uma pausa, e elas esperam. Você pula uma linha ou fala do seu jeito, e o roteiro encontra você de novo. Sem ajustar velocidade e sem controle remoto.

NO SEU CELULAR, NÃO NA NUVEM
A sua voz é reconhecida no próprio celular. Nenhum som e nenhuma palavra são enviados. Os arquivos de voz são baixados uma vez e depois funciona sem conexão.
Acompanha você em português, inglês, espanhol, francês, alemão, italiano, holandês, sueco, turco, russo, árabe, hebraico, japonês, coreano, chinês, tailandês, vietnamita e indonésio. Em qualquer outro idioma, o texto anda no seu ritmo enquanto você fala e espera quando você para.

GRAVE ENQUANTO LÊ
Com a câmera frontal ou a traseira. O texto nunca aparece no vídeo e não há marca-d’água. Cada gravação fica salva no seu celular. Na vertical ou na horizontal, o texto fica sempre perto da lente.

TRAGA O SEU ROTEIRO
Escreva, cole ou abra um arquivo do Word, PowerPoint, OpenDocument, RTF ou de texto. O PowerPoint traz as anotações. Você também pode compartilhar um texto com o YapScroll a partir de outro app.

DO SEU JEITO
Tamanho do texto, velocidade em palavras por minuto, contagem regressiva e texto espelhado para teleprompter com vidro.

GRÁTIS, OU SEM LIMITE
Praticar e gravar em velocidade fixa é grátis, quantas vezes quiser. Três gravações por semana com “Seguir voz” também. O YapScroll Pro tira o limite: por mês, por ano ou com um pagamento único.
Sem conta e sem anúncios."""),
"nl-NL": ("Teleprompter", "Je tekst staat onder de camera en volgt je stem terwijl je filmt.",
"""Kijk in de lens en praat gewoon. YapScroll zet je tekst vlak onder de camera en laat hem met je stem meelopen terwijl je filmt.

HIJ VOLGT JE STEM
Je leest, en de woorden lopen mee. Je pauzeert, en ze wachten. Je slaat een regel over of zegt het op je eigen manier, en de tekst vindt je terug. Geen snelheid instellen, geen afstandsbediening.

OP JE TELEFOON, NIET IN EEN CLOUD
Je stem wordt op de telefoon zelf herkend. Er wordt geen geluid en geen woord verstuurd. De spraakbestanden worden één keer opgehaald, daarna werkt het zonder verbinding.
Hij volgt je in het Nederlands, Engels, Duits, Frans, Spaans, Portugees, Italiaans, Zweeds, Turks, Russisch, Arabisch, Hebreeuws, Japans, Koreaans, Chinees, Thais, Vietnamees en Indonesisch. In elke andere taal loopt de tekst op jouw snelheid terwijl je praat en wacht hij als je stil bent.

FILM TERWIJL JE LEEST
Met de camera aan de voor- of achterkant. De tekst staat nooit in de video en er is geen watermerk. Elke opname wordt op je telefoon bewaard. Rechtop of liggend: de tekst staat altijd vlak bij de lens.

NEEM JE TEKST MEE
Schrijf, plak of open een Word-, PowerPoint-, OpenDocument-, RTF- of tekstbestand. PowerPoint neemt de notities mee. Je kunt ook tekst uit een andere app met YapScroll delen.

ZOALS JIJ LEEST
Tekstgrootte, snelheid in woorden per minuut, aftellen en gespiegelde tekst voor een autocue met glas.

GRATIS, OF ZONDER LIMIET
Oefenen en opnemen op een vaste snelheid is gratis, zo vaak je wilt. Drie opnamen per week met ‘Stem volgen’ ook. YapScroll Pro haalt de limiet weg: per maand, per jaar of met één betaling.
Geen account en geen reclame."""),
"sv-SE": ("Teleprompter", "Ditt manus ligger under kameran och följer din röst medan du filmar.",
"""Titta in i objektivet och prata. YapScroll lägger ditt manus precis under kameran och flyttar det med din röst medan du filmar.

FÖLJER DIN RÖST
Du läser, och orden följer med. Du gör en paus, och de väntar. Du hoppar över en rad eller säger det på ditt sätt, och manuset hittar dig igen. Ingen hastighet att ställa in, ingen fjärrkontroll.

I DIN TELEFON, INTE I ETT MOLN
Din röst känns igen i själva telefonen. Inget ljud och inga ord skickas någonstans. Språkfilerna hämtas en gång, sedan fungerar det utan anslutning.
Den följer dig på svenska, engelska, tyska, franska, spanska, portugisiska, italienska, nederländska, turkiska, ryska, arabiska, hebreiska, japanska, koreanska, kinesiska, thailändska, vietnamesiska och indonesiska. På alla andra språk går texten i din takt medan du talar och väntar när du är tyst.

FILMA MEDAN DU LÄSER
Med främre eller bakre kameran. Texten syns aldrig i videon och det finns ingen vattenstämpel. Varje tagning sparas i telefonen. Stående eller liggande: texten är alltid nära linsen.

TA MED DITT MANUS
Skriv, klistra in eller öppna en Word-, PowerPoint-, OpenDocument-, RTF- eller textfil. PowerPoint tar med sina anteckningar. Du kan också dela text till YapScroll från en annan app.

SOM DU VILL HA DET
Textstorlek, hastighet i ord per minut, nedräkning och spegelvänd text för en teleprompter med glas.

GRATIS, ELLER UTAN GRÄNS
Att öva och spela in med fast hastighet är gratis, så ofta du vill. Det är tre tagningar i veckan med ”Följ rösten” också. YapScroll Pro tar bort gränsen: per månad, per år eller med en enda betalning.
Inget konto och ingen reklam."""),
"da-DK": ("Teleprompter", "Dit manuskript ligger under kameraet og følger din stemme, mens du filmer.",
"""Kig ind i linsen og tal. YapScroll lægger dit manuskript lige under kameraet og flytter det med din stemme, mens du filmer.

DET FØLGER DIG
Du læser, og ordene følger med. Du holder en pause, og de venter. Ingen fjernbetjening.

PÅ DIN TELEFON, IKKE I EN SKY
Din stemme genkendes på selve telefonen. Ingen lyd og ingen ord sendes nogen steder hen. På dansk går teksten i dit tempo, mens du taler, og venter, når du er stille. På 18 sprog, blandt dem engelsk, tysk, svensk, fransk og spansk, følger den hvert ord og finder dig igen, når du springer en linje over. Sprogfilerne hentes én gang.

FILM, MENS DU LÆSER
Med kameraet foran eller bagpå. Teksten er aldrig med i videoen, og der er intet vandmærke. Hver optagelse gemmes på din telefon. Lodret eller vandret: teksten er altid tæt på linsen.

TAG DIT MANUSKRIPT MED
Skriv, indsæt eller åbn en Word-, PowerPoint-, OpenDocument-, RTF- eller tekstfil. PowerPoint tager sine noter med. Du kan også dele tekst til YapScroll fra en anden app.

SOM DU LÆSER
Tekststørrelse, hastighed i ord pr. minut, nedtælling og spejlvendt tekst til en teleprompter med glas.

GRATIS, ELLER UDEN GRÆNSE
At øve og optage med fast hastighed er gratis, så tit du vil. Det er tre optagelser om ugen med »Følg stemmen« også. YapScroll Pro fjerner grænsen: pr. måned, pr. år eller med én betaling.
Ingen konto og ingen reklamer."""),
"no-NO": ("Teleprompter", "Manuset ligger under kameraet og følger stemmen din mens du filmer.",
"""Se inn i linsen og snakk. YapScroll legger manuset rett under kameraet og flytter det med stemmen din mens du filmer.

DET FØLGER DEG
Du leser, og ordene følger med. Du tar en pause, og de venter. Ingen fjernkontroll.

PÅ TELEFONEN, IKKE I EN SKY
Stemmen din gjenkjennes på selve telefonen. Ingen lyd og ingen ord sendes noe sted. På norsk går teksten i ditt tempo mens du snakker, og venter når du er stille. På 18 språk, blant dem engelsk, tysk, svensk, fransk og spansk, følger den hvert ord og finner deg igjen når du hopper over en linje. Språkfilene hentes én gang.

FILM MENS DU LESER
Med kameraet foran eller bak. Teksten er aldri med i videoen, og det er ikke noe vannmerke. Hvert opptak lagres på telefonen. Stående eller liggende: teksten er alltid nær linsen.

TA MED MANUSET
Skriv, lim inn eller åpne en Word-, PowerPoint-, OpenDocument-, RTF- eller tekstfil. PowerPoint tar med notatene. Du kan også dele tekst til YapScroll fra en annen app.

SLIK DU LESER
Tekststørrelse, hastighet i ord per minutt, nedtelling og speilvendt tekst for en teleprompter med glass.

GRATIS, ELLER UTEN GRENSE
Å øve og ta opp med fast hastighet er gratis, så ofte du vil. Det er tre opptak i uken med «Følg stemmen» også. YapScroll Pro fjerner grensen: per måned, per år eller med én betaling.
Ingen konto og ingen reklame."""),
"pl-PL": ("Teleprompter", "Twój tekst jest pod obiektywem i podąża za głosem, gdy nagrywasz.",
"""Patrz w obiektyw i po prostu mów. YapScroll umieszcza tekst tuż pod kamerą i przesuwa go razem z twoim głosem, gdy nagrywasz.

IDZIE ZA TOBĄ
Czytasz, a słowa idą z tobą. Robisz pauzę, a one czekają. Bez pilota.

W TWOIM TELEFONIE, NIE W CHMURZE
Głos jest rozpoznawany w samym telefonie. Żaden dźwięk i żadne słowo nie są nigdzie wysyłane. Po polsku tekst przesuwa się w twoim tempie, gdy mówisz, i czeka, gdy milczysz. W 18 językach, między innymi angielskim, niemieckim, hiszpańskim, francuskim i rosyjskim, śledzi każde słowo i odnajduje cię, gdy pominiesz linijkę. Pliki językowe pobierają się raz.

NAGRYWAJ, CZYTAJĄC
Przednią lub tylną kamerą. Tekstu nigdy nie ma w filmie i nie ma znaku wodnego. Każde ujęcie zapisuje się w telefonie. W pionie i w poziomie tekst jest zawsze tuż przy obiektywie.

WEŹ SWÓJ TEKST
Napisz, wklej albo otwórz plik Word, PowerPoint, OpenDocument, RTF lub tekstowy. PowerPoint przenosi notatki prelegenta. Możesz też udostępnić tekst do YapScroll z innej aplikacji.

TAK, JAK CZYTASZ
Rozmiar tekstu, tempo w słowach na minutę, odliczanie i lustrzany tekst do promptera z szybą.

ZA DARMO ALBO BEZ LIMITU
Ćwiczenie i nagrywanie ze stałym tempem są darmowe, ile razy chcesz. Trzy ujęcia tygodniowo z opcją „Za głosem” też. YapScroll Pro usuwa limit: co miesiąc, co rok albo jedną płatnością.
Bez konta i bez reklam."""),
"tr-TR": ("Teleprompter", "Metnin kameranın hemen altında durur ve çekim yaparken sesini takip eder.",
"""Objektife bak ve konuş. YapScroll metnini kameranın hemen altına koyar ve çekim yaparken sesinle birlikte ilerletir.

SESİNİ TAKİP EDER
Okursun, kelimeler seninle ilerler. Durursun, beklerler. Bir satırı atlar ya da kendi sözlerinle söylersen metin seni yeniden bulur. Hız ayarı yok, kumanda yok.

TELEFONUNDA, BULUTTA DEĞİL
Sesin telefonun kendisinde tanınır. Hiçbir ses ve hiçbir kelime bir yere gönderilmez. Ses dosyaları bir kez indirilir, sonra bağlantı olmadan çalışır.
Seni Türkçe, İngilizce, Almanca, Fransızca, İspanyolca, Portekizce, İtalyanca, Felemenkçe, İsveççe, Rusça, Arapça, İbranice, Japonca, Korece, Çince, Tayca, Vietnamca ve Endonezce takip eder. Diğer dillerde metin sen konuşurken senin hızında ilerler, sustuğunda bekler.

OKURKEN ÇEK
Ön ya da arka kamerayla. Metin videoda hiç görünmez ve filigran yoktur. Her çekim telefonuna kaydedilir. Dikey ya da yatay: metin hep merceğin yanında durur.

METNİNİ GETİR
Yaz, yapıştır ya da Word, PowerPoint, OpenDocument, RTF veya metin dosyası aç. PowerPoint konuşmacı notlarını getirir. Başka bir uygulamadan YapScroll'a metin de paylaşabilirsin.

OKUDUĞUN GİBİ
Yazı boyutu, dakikada kelime olarak hız, geri sayım ve camlı prompter için aynalanmış metin.

ÜCRETSİZ YA DA SINIRSIZ
Prova yapmak ve sabit hızda çekim ücretsizdir, istediğin kadar. Haftada üç “Sesi takip et” çekimi de öyle. YapScroll Pro sınırı kaldırır: aylık, yıllık ya da tek ödemeyle.
Hesap yok, reklam yok."""),
"ja-JP": ("声で進むプロンプター", "台本がカメラのすぐ下に表示され、話す声に合わせて進みます。読みながらそのまま撮影。",
"""レンズを見て、そのまま話すだけ。YapScrollは台本をカメラのすぐ下に表示し、撮影中、あなたの声に合わせて進めます。

声についてくる
読めば文字が進み、止まれば待ちます。行を飛ばしても、言い回しを変えても、台本があなたの場所を見つけ直します。速度の設定もリモコンもいりません。

クラウドではなく、スマホの中で
声の認識はスマホ本体で行います。音声も言葉もどこにも送られません。音声ファイルのダウンロードは最初の一度だけ。その後は通信なしで使えます。
日本語、英語、中国語、韓国語、スペイン語、ポルトガル語、フランス語、ドイツ語、イタリア語、オランダ語、スウェーデン語、トルコ語、ロシア語、アラビア語、ヘブライ語、タイ語、ベトナム語、インドネシア語に対応。その他の言語では、話している間あなたの速さで進み、止まると待ちます。

読みながら撮影
前面カメラでも背面カメラでも。台本は動画に映らず、透かしも入りません。撮影した動画はスマホに保存されます。縦向きでも横向きでも、台本はいつもレンズのすぐそばに表示されます。

台本を持ち込む
書く、貼り付ける、またはWord、PowerPoint、OpenDocument、RTF、テキストのファイルを開くだけ。PowerPointは発表者ノートも読み込みます。ほかのアプリからテキストを共有することもできます。

読みやすいように
文字の大きさ、1分あたりの単語数での速度、カウントダウン、ハーフミラー式プロンプター用の左右反転。

無料でも、無制限でも
練習と一定の速さでの撮影は、何度でも無料。「声に合わせる」での撮影も週3回まで無料です。YapScroll Proなら無制限に。月額、年額、買い切りから選べます。
アカウント不要、広告なし。"""),
"ko-KR": ("음성 프롬프터", "대본이 카메라 바로 아래에 뜨고, 촬영하는 동안 목소리를 따라 움직입니다.",
"""렌즈를 보고 그냥 말하세요. YapScroll은 대본을 카메라 바로 아래에 띄우고, 촬영하는 동안 목소리에 맞춰 움직입니다.

목소리를 따라갑니다
읽으면 글자가 함께 움직이고, 멈추면 기다립니다. 한 줄을 건너뛰거나 다르게 말해도 대본이 읽는 위치를 다시 찾습니다. 속도 설정도 리모컨도 필요 없습니다.

클라우드가 아닌 내 휴대폰에서
목소리는 휴대폰 안에서 인식됩니다. 소리도 말도 어디로도 전송되지 않습니다. 음성 파일은 처음 한 번만 받으면 되고, 그다음에는 연결 없이 작동합니다.
한국어, 영어, 일본어, 중국어, 스페인어, 포르투갈어, 프랑스어, 독일어, 이탈리아어, 네덜란드어, 스웨덴어, 튀르키예어, 러시아어, 아랍어, 히브리어, 태국어, 베트남어, 인도네시아어를 따라갑니다. 다른 언어에서는 말하는 동안 내 속도로 움직이고, 멈추면 기다립니다.

읽으면서 촬영
전면 카메라로도 후면 카메라로도 됩니다. 대본은 영상에 나오지 않고 워터마크도 없습니다. 촬영한 영상은 휴대폰에 저장됩니다. 세로로 찍든 가로로 찍든 대본은 항상 렌즈 가까이에 있습니다.

대본 가져오기
직접 쓰거나 붙여넣거나 Word, PowerPoint, OpenDocument, RTF, 텍스트 파일을 여세요. PowerPoint는 발표자 노트까지 가져옵니다. 다른 앱에서 YapScroll로 텍스트를 공유할 수도 있습니다.

읽기 편하게
글자 크기, 분당 단어 수로 정하는 속도, 카운트다운, 유리 프롬프터용 좌우 반전.

무료, 또는 무제한
연습과 고정 속도 촬영은 몇 번이든 무료입니다. ‘목소리 따라가기’ 촬영도 일주일에 세 번 무료입니다. YapScroll Pro는 제한을 없앱니다. 월간, 연간, 평생 이용권 중에서 고르세요.
계정도 광고도 없습니다."""),
"zh-CN": ("语音提词器", "台词就在镜头下方，录制时跟着你的声音走。",
"""看着镜头，开口说就好。YapScroll 把台词放在镜头正下方，在你录制时跟着你的声音移动。

跟随你的声音
你读，文字就跟着走；你停，它就等着。跳过一行，或者换个说法，台词也能重新找到你。不用调速度，也不用遥控器。

在手机上，不在云端
声音在手机本机识别，不会把任何声音或文字发到别处。语音文件只需下载一次，之后无需联网。
支持中文、英语、日语、韩语、西班牙语、葡萄牙语、法语、德语、意大利语、荷兰语、瑞典语、土耳其语、俄语、阿拉伯语、希伯来语、泰语、越南语和印度尼西亚语。其他语言则在你说话时按你的速度移动，停下时等待。

边读边录
前后摄像头都可以。台词不会出现在视频里，也没有水印。每段视频都保存在手机上。竖拍横拍都行，台词始终紧挨着镜头。

带上你的稿子
直接写、粘贴，或打开 Word、PowerPoint、OpenDocument、RTF 或文本文件。PowerPoint 会带上演讲者备注。也可以从其他应用把文字分享到 YapScroll。

按你的习惯来
文字大小、每分钟字数、倒计时，以及用于玻璃提词器的镜像文字。

免费，或不限次数
练习和固定速度录制免费，次数不限。“跟随声音”录制每周也有三次免费。YapScroll Pro 不限次数：按月、按年或一次买断。
无需账号，没有广告。"""),
"zh-TW": ("語音提詞機", "講稿就在鏡頭下方，錄影時跟著你的聲音走。",
"""看著鏡頭，開口說就好。YapScroll 把講稿放在鏡頭正下方，在你錄影時跟著你的聲音移動。

跟隨你的聲音
你唸，文字就跟著走；你停，它就等著。跳過一行，或換個說法，講稿也能重新找到你。不用調速度，也不用遙控器。

在手機上，不在雲端
聲音在手機本機辨識，不會把任何聲音或文字傳到別處。語音檔只需下載一次，之後不用連線。
支援中文、英文、日文、韓文、西班牙文、葡萄牙文、法文、德文、義大利文、荷蘭文、瑞典文、土耳其文、俄文、阿拉伯文、希伯來文、泰文、越南文和印尼文。其他語言則在你說話時依你的速度移動，停下時等待。

邊唸邊錄
前後鏡頭都可以。講稿不會出現在影片裡，也沒有浮水印。每段影片都存在手機上。直拍橫拍都行，講稿始終緊靠鏡頭。

帶上你的講稿
直接寫、貼上，或開啟 Word、PowerPoint、OpenDocument、RTF 或文字檔。PowerPoint 會帶上演講者備忘稿。也可以從其他 App 把文字分享到 YapScroll。

照你的習慣
文字大小、每分鐘字數、倒數，以及適用於玻璃提詞機的左右反轉文字。

免費，或不限次數
練習和固定速度錄影免費，次數不限。「跟隨聲音」錄影每週也有三次免費。YapScroll Pro 不限次數：按月、按年或一次買斷。
不需帳號，沒有廣告。"""),
"uk": ("Телесуфлер", "Ваш текст під камерою і рухається за вашим голосом, поки ви знімаєте.",
"""Дивіться в об’єктив і просто говоріть. YapScroll показує ваш текст одразу під камерою і рухає його разом із вашим голосом, поки ви знімаєте.

ВІН ІДЕ ЗА ВАМИ
Ви читаєте, і слова рухаються з вами. Ви робите паузу, і вони чекають. Без пульта.

У ВАШОМУ ТЕЛЕФОНІ, А НЕ В ХМАРІ
Голос розпізнається в самому телефоні. Жоден звук і жодне слово нікуди не надсилаються. Українською текст рухається у вашому темпі, поки ви говорите, і чекає, коли ви мовчите. 18 мовами, зокрема англійською, німецькою, іспанською та французькою, він стежить за кожним словом і знаходить вас, якщо ви пропустите рядок. Мовні файли завантажуються один раз.

ЗНІМАЙТЕ, ЧИТАЮЧИ
Передньою чи задньою камерою. Тексту ніколи немає у відео, водяного знака теж. Кожен дубль зберігається в телефоні. Вертикально чи горизонтально: текст завжди біля об’єктива.

ВІЗЬМІТЬ СВІЙ ТЕКСТ
Напишіть, вставте або відкрийте файл Word, PowerPoint, OpenDocument, RTF чи текстовий. PowerPoint приносить нотатки доповідача. Можна також поділитися текстом із YapScroll з іншого застосунку.

ТАК, ЯК ВИ ЧИТАЄТЕ
Розмір тексту, швидкість у словах за хвилину, зворотний відлік і дзеркальний текст для телесуфлера зі склом.

БЕЗКОШТОВНО АБО БЕЗ ОБМЕЖЕНЬ
Репетиції та знімання зі сталою швидкістю безкоштовні, скільки завгодно. Три дублі на тиждень із режимом «За голосом» теж. YapScroll Pro знімає обмеження: щомісяця, щороку або одним платежем.
Без облікового запису й без реклами."""),
"ru-RU": ("Телесуфлёр", "Текст стоит под камерой и движется за вашим голосом во время съёмки.",
"""Смотрите в объектив и просто говорите. YapScroll показывает ваш текст прямо под камерой и двигает его вместе с вашим голосом, пока вы снимаете.

ТЕКСТ ИДЁТ ЗА ГОЛОСОМ
Вы читаете, и слова движутся с вами. Вы делаете паузу, и они ждут. Пропустили строку или сказали по-своему, и текст снова вас находит. Не нужно настраивать скорость, не нужен пульт.

В ТЕЛЕФОНЕ, А НЕ В ОБЛАКЕ
Голос распознаётся в самом телефоне. Ни звук, ни слова никуда не отправляются. Речевые файлы загружаются один раз, потом всё работает без сети.
Приложение следит за речью на русском, английском, испанском, португальском, французском, немецком, итальянском, нидерландском, шведском, турецком, арабском, иврите, японском, корейском, китайском, тайском, вьетнамском и индонезийском. На любом другом языке текст движется в вашем темпе, пока вы говорите, и ждёт, когда вы молчите.

СНИМАЙТЕ, ЧИТАЯ
Передней или задней камерой. Текста никогда нет в видео, водяного знака тоже. Каждый дубль сохраняется в телефоне. Вертикально или горизонтально: текст всегда рядом с объективом.

ВОЗЬМИТЕ СВОЙ ТЕКСТ
Напишите, вставьте или откройте файл Word, PowerPoint, OpenDocument, RTF или текстовый. PowerPoint приносит заметки докладчика. Можно и поделиться текстом с YapScroll из другого приложения.

ТАК, КАК ВЫ ЧИТАЕТЕ
Размер текста, скорость в словах в минуту, обратный отсчёт и зеркальный текст для стеклянного телесуфлёра.

БЕСПЛАТНО ИЛИ БЕЗ ОГРАНИЧЕНИЙ
Репетиции и съёмка с постоянной скоростью бесплатны, сколько угодно. Три дубля в неделю в режиме «За голосом» тоже. YapScroll Pro снимает ограничение: помесячно, на год или одним платежом.
Без аккаунта и без рекламы."""),
"cs-CZ": ("Čtečka textu", "Váš text je pod kamerou a při natáčení se posouvá podle vašeho hlasu.",
"""Dívejte se do objektivu a prostě mluvte. YapScroll je teleprompter, který ukazuje text hned pod kamerou a při natáčení ho posouvá s vaším hlasem.

JDE S VÁMI
Čtete a slova jdou s vámi. Uděláte pauzu a ona počkají. Bez dálkového ovládání.

VE VAŠEM TELEFONU, NE V CLOUDU
Hlas se rozpoznává přímo v telefonu. Žádný zvuk ani slovo se nikam neposílá. V češtině se text posouvá vaším tempem, když mluvíte, a čeká, když mlčíte. V 18 jazycích, například v angličtině, němčině, španělštině a francouzštině, sleduje každé slovo a najde vás, i když přeskočíte řádek. Jazykové soubory se stáhnou jednou.

NATÁČEJTE PŘI ČTENÍ
Přední i zadní kamerou. Text ve videu nikdy není a vodoznak také ne. Každý záběr se uloží do telefonu. Na výšku i na šířku je text vždy hned u objektivu.

VEZMĚTE SI SVŮJ TEXT
Napište, vložte nebo otevřete soubor Word, PowerPoint, OpenDocument, RTF nebo textový soubor. PowerPoint přinese poznámky řečníka. Text můžete do YapScrollu sdílet i z jiné aplikace.

TAK, JAK ČTETE
Velikost textu, rychlost ve slovech za minutu, odpočet a zrcadlený text pro teleprompter se sklem.

ZDARMA, NEBO BEZ LIMITU
Cvičení a natáčení stálou rychlostí je zdarma, kolikrát chcete. Tři záběry týdně s funkcí „Podle hlasu“ také. YapScroll Pro limit ruší: měsíčně, ročně nebo jednou platbou.
Bez účtu a bez reklam."""),
"sk": ("Čítačka textu", "Váš text je pod kamerou a pri nakrúcaní sa posúva podľa vášho hlasu.",
"""Pozerajte sa do objektívu a jednoducho hovorte. YapScroll je teleprompter, ktorý ukazuje text hneď pod kamerou a pri nakrúcaní ho posúva s vaším hlasom.

IDE S VAMI
Čítate a slová idú s vami. Urobíte pauzu a ony počkajú. Bez diaľkového ovládania.

VO VAŠOM TELEFÓNE, NIE V CLOUDE
Hlas sa rozpoznáva priamo v telefóne. Žiadny zvuk ani slovo sa nikam neposiela. V slovenčine sa text posúva vaším tempom, keď hovoríte, a čaká, keď mlčíte. V 18 jazykoch, napríklad v angličtine, nemčine, španielčine a francúzštine, sleduje každé slovo a nájde vás, aj keď preskočíte riadok. Jazykové súbory sa stiahnu raz.

NAKRÚCAJTE PRI ČÍTANÍ
Prednou aj zadnou kamerou. Text vo videu nikdy nie je a vodoznak tiež nie. Každý záber sa uloží do telefónu. Na výšku aj na šírku je text vždy hneď pri objektíve.

VEZMITE SI SVOJ TEXT
Napíšte, vložte alebo otvorte súbor Word, PowerPoint, OpenDocument, RTF alebo textový súbor. PowerPoint prinesie poznámky rečníka. Text môžete do YapScrollu zdieľať aj z inej aplikácie.

TAK, AKO ČÍTATE
Veľkosť textu, rýchlosť v slovách za minútu, odpočítavanie a zrkadlený text pre teleprompter so sklom.

ZADARMO, ALEBO BEZ LIMITU
Cvičenie a nakrúcanie stálou rýchlosťou je zadarmo, koľkokrát chcete. Tri zábery týždenne s funkciou „Podľa hlasu“ tiež. YapScroll Pro limit ruší: mesačne, ročne alebo jednou platbou.
Bez účtu a bez reklám."""),
"fi-FI": ("Teleprompteri", "Tekstisi on kameran alla ja seuraa ääntäsi, kun kuvaat.",
"""Katso linssiin ja puhu. YapScroll näyttää tekstisi heti kameran alla ja siirtää sitä äänesi mukana, kun kuvaat.

SE KULKEE MUKANASI
Luet, ja sanat kulkevat mukana. Pidät tauon, ja ne odottavat. Kaukosäädintä ei tarvita.

PUHELIMESSASI, EI PILVESSÄ
Äänesi tunnistetaan puhelimessa itsessään. Ääntä tai sanoja ei lähetetä minnekään. Suomeksi teksti liikkuu omaa tahtiasi, kun puhut, ja odottaa, kun olet hiljaa. 18 kielellä, muun muassa englanniksi, ruotsiksi, saksaksi ja espanjaksi, se seuraa jokaista sanaa ja löytää sinut, vaikka hyppäät rivin yli. Kielitiedostot haetaan kerran.

KUVAA LUKIESSASI
Etu- tai takakameralla. Teksti ei koskaan näy videossa, eikä vesileimaa ole. Jokainen otos tallentuu puhelimeen. Pysty- ja vaakakuvassa teksti on aina linssin vieressä.

TUO TEKSTISI
Kirjoita, liitä tai avaa Word-, PowerPoint-, OpenDocument-, RTF- tai tekstitiedosto. PowerPoint tuo puhujan muistiinpanot. Voit myös jakaa tekstin YapScrolliin toisesta sovelluksesta.

NIIN KUIN SINÄ LUET
Tekstin koko, nopeus sanoina minuutissa, lähtölaskenta ja peilattu teksti lasillista teleprompteria varten.

ILMAINEN TAI RAJATON
Harjoittelu ja kuvaaminen tasaisella nopeudella on ilmaista, niin usein kuin haluat. Samoin kolme otosta viikossa Seuraa ääntä -toiminnolla. YapScroll Pro poistaa rajan: kuukausittain, vuosittain tai yhdellä maksulla.
Ei tiliä eikä mainoksia."""),
"hu-HU": ("Súgógép", "A szöveged a kamera alatt van, és felvétel közben a hangodat követi.",
"""Nézz az objektívbe, és egyszerűen beszélj. A YapScroll közvetlenül a kamera alatt mutatja a szövegedet, és felvétel közben a hangoddal együtt mozgatja.

VELED HALAD
Olvasol, és a szavak veled mennek. Szünetet tartasz, és megvárnak. Távirányító nélkül.

A TELEFONODON, NEM A FELHŐBEN
A hangodat maga a telefon ismeri fel. Se hang, se szó nem megy el sehová. Magyarul a szöveg a te tempódban halad, amíg beszélsz, és vár, amikor elhallgatsz. 18 nyelven, köztük angolul, németül, spanyolul és franciául, minden szót követ, és akkor is megtalál, ha kihagysz egy sort. A nyelvi fájlokat csak egyszer kell letölteni.

VEDD FEL OLVASÁS KÖZBEN
Az elülső vagy a hátsó kamerával. A szöveg soha nem látszik a videón, és vízjel sincs. Minden felvétel a telefonodra kerül. Állítva vagy fektetve a szöveg mindig az objektív mellett van.

HOZD A SZÖVEGEDET
Írd meg, illeszd be, vagy nyiss meg egy Word-, PowerPoint-, OpenDocument-, RTF- vagy szövegfájlt. A PowerPoint az előadói jegyzeteket is hozza. Más alkalmazásból is megoszthatsz szöveget a YapScroll-lal.

AHOGY TE OLVASOL
Betűméret, tempó szó/percben, visszaszámlálás és tükrözött szöveg üveges súgógéphez.

INGYEN VAGY KORLÁT NÉLKÜL
A gyakorlás és az állandó tempójú felvétel ingyenes, ahányszor csak akarod. Heti három felvétel Hangkövetéssel szintén. A YapScroll Pro megszünteti a korlátot: havonta, évente vagy egyetlen fizetéssel.
Nincs fiók, nincs reklám."""),
"ro": ("Teleprompter", "Textul tău stă sub cameră și îți urmează vocea în timp ce filmezi.",
"""Privește în obiectiv și vorbește. YapScroll îți pune textul chiar sub cameră și îl mișcă odată cu vocea ta în timp ce filmezi.

MERGE CU TINE
Citești, iar cuvintele merg cu tine. Faci o pauză, iar ele așteaptă. Fără telecomandă.

PE TELEFONUL TĂU, NU ÎN CLOUD
Vocea ta este recunoscută chiar pe telefon. Niciun sunet și niciun cuvânt nu sunt trimise nicăieri. În română, textul merge în ritmul tău cât vorbești și așteaptă când taci. În 18 limbi, printre care engleza, germana, spaniola, franceza și italiana, urmărește fiecare cuvânt și te regăsește când sari un rând. Fișierele de limbă se descarcă o singură dată.

FILMEAZĂ ÎN TIMP CE CITEȘTI
Cu camera din față sau din spate. Textul nu apare niciodată în video și nu există filigran. Fiecare filmare se salvează pe telefon. Pe verticală sau pe orizontală, textul stă mereu lângă obiectiv.

ADU-ȚI TEXTUL
Scrie-l, lipește-l sau deschide un fișier Word, PowerPoint, OpenDocument, RTF sau text. PowerPoint aduce și notele vorbitorului. Poți trimite text către YapScroll și din altă aplicație.

AȘA CUM CITEȘTI TU
Mărimea textului, viteza în cuvinte pe minut, numărătoare inversă și text oglindit pentru un teleprompter cu sticlă.

GRATUIT SAU FĂRĂ LIMITĂ
Exersarea și filmarea cu viteză fixă sunt gratuite, de câte ori vrei. La fel și trei filmări pe săptămână cu „După voce”. YapScroll Pro elimină limita: lunar, anual sau cu o singură plată.
Fără cont și fără reclame."""),
"el-GR": ("Teleprompter", "Το κείμενό σου κάτω από την κάμερα ακολουθεί τη φωνή σου όσο τραβάς βίντεο.",
"""Κοίτα τον φακό και απλώς μίλα. Το YapScroll βάζει το κείμενό σου ακριβώς κάτω από την κάμερα και το κινεί με τη φωνή σου όσο τραβάς βίντεο.

ΠΗΓΑΙΝΕΙ ΜΑΖΙ ΣΟΥ
Διαβάζεις και οι λέξεις προχωρούν μαζί σου. Κάνεις παύση και περιμένουν. Χωρίς τηλεχειριστήριο.

ΣΤΟ ΚΙΝΗΤΟ ΣΟΥ, ΟΧΙ ΣΕ CLOUD
Η φωνή σου αναγνωρίζεται στο ίδιο το κινητό. Κανένας ήχος και καμία λέξη δεν στέλνονται πουθενά. Στα ελληνικά το κείμενο κινείται στον ρυθμό σου όσο μιλάς και περιμένει όταν σωπαίνεις. Σε 18 γλώσσες, ανάμεσά τους αγγλικά, γερμανικά, ισπανικά, γαλλικά και ιταλικά, ακολουθεί κάθε λέξη και σε ξαναβρίσκει αν πηδήξεις μια γραμμή. Τα αρχεία γλώσσας κατεβαίνουν μία φορά.

ΤΡΑΒΑ ΒΙΝΤΕΟ ΚΑΘΩΣ ΔΙΑΒΑΖΕΙΣ
Με την μπροστινή ή την πίσω κάμερα. Το κείμενο δεν φαίνεται ποτέ στο βίντεο και δεν υπάρχει υδατογράφημα. Κάθε λήψη αποθηκεύεται στο κινητό σου. Όρθια ή πλάγια, το κείμενο είναι πάντα δίπλα στον φακό.

ΦΕΡΕ ΤΟ ΚΕΙΜΕΝΟ ΣΟΥ
Γράψε, επικόλλησε ή άνοιξε αρχείο Word, PowerPoint, OpenDocument, RTF ή κειμένου. Το PowerPoint φέρνει τις σημειώσεις ομιλητή. Μπορείς επίσης να στείλεις κείμενο στο YapScroll από άλλη εφαρμογή.

ΟΠΩΣ ΔΙΑΒΑΖΕΙΣ ΕΣΥ
Μέγεθος κειμένου, ταχύτητα σε λέξεις ανά λεπτό, αντίστροφη μέτρηση και καθρεφτισμένο κείμενο για teleprompter με τζάμι.

ΔΩΡΕΑΝ Ή ΧΩΡΙΣ ΟΡΙΟ
Η εξάσκηση και η λήψη με σταθερή ταχύτητα είναι δωρεάν, όσες φορές θέλεις. Το ίδιο και τρεις λήψεις την εβδομάδα «Με τη φωνή». Το YapScroll Pro καταργεί το όριο: ανά μήνα, ανά έτος ή με μία πληρωμή.
Χωρίς λογαριασμό και χωρίς διαφημίσεις."""),
"hr": ("Teleprompter", "Tvoj tekst stoji ispod kamere i prati tvoj glas dok snimaš.",
"""Gledaj u objektiv i samo govori. YapScroll stavlja tekst odmah ispod kamere i pomiče ga s tvojim glasom dok snimaš.

IDE S TOBOM
Čitaš, a riječi idu s tobom. Zastaneš, a one čekaju. Bez daljinskog upravljača.

NA TVOM MOBITELU, NE U OBLAKU
Glas se prepoznaje na samom mobitelu. Nijedan zvuk i nijedna riječ ne šalju se nikamo. Na hrvatskom se tekst pomiče tvojim tempom dok govoriš i čeka kad šutiš. Na 18 jezika, među njima engleskom, njemačkom, španjolskom, francuskom i talijanskom, prati svaku riječ i pronađe te kad preskočiš redak. Jezične datoteke preuzimaju se jednom.

SNIMAJ DOK ČITAŠ
Prednjom ili stražnjom kamerom. Teksta nikad nema u videu, a nema ni vodenog žiga. Svaka snimka sprema se na mobitel. Uspravno ili vodoravno, tekst je uvijek uz objektiv.

DONESI SVOJ TEKST
Napiši ga, zalijepi ili otvori datoteku Word, PowerPoint, OpenDocument, RTF ili tekstualnu datoteku. PowerPoint donosi bilješke govornika. Tekst možeš podijeliti u YapScroll i iz druge aplikacije.

KAKO TI ČITAŠ
Veličina teksta, brzina u riječima u minuti, odbrojavanje i zrcaljeni tekst za teleprompter sa staklom.

BESPLATNO ILI BEZ OGRANIČENJA
Vježbanje i snimanje stalnom brzinom besplatno je, koliko god puta želiš. Tako i tri snimke tjedno uz „Prati glas”. YapScroll Pro uklanja ograničenje: mjesečno, godišnje ili jednim plaćanjem.
Bez računa i bez oglasa."""),
"vi": ("Máy nhắc chữ", "Kịch bản nằm ngay dưới camera và chạy theo giọng nói khi bạn quay.",
"""Nhìn vào ống kính và cứ nói thôi. YapScroll đặt kịch bản ngay dưới camera và cho chữ chạy theo giọng nói của bạn khi quay.

CHẠY THEO GIỌNG NÓI
Bạn đọc, chữ đi cùng bạn. Bạn ngừng, chữ đợi. Bỏ qua một dòng hay nói theo cách của mình, kịch bản vẫn tìm lại đúng chỗ. Không cần chỉnh tốc độ, không cần điều khiển.

TRÊN ĐIỆN THOẠI, KHÔNG TRÊN ĐÁM MÂY
Giọng nói được nhận dạng ngay trên điện thoại. Không âm thanh hay từ nào được gửi đi đâu. Tệp giọng nói chỉ tải một lần, sau đó dùng được khi không có mạng.
Hỗ trợ tiếng Việt, Anh, Trung, Nhật, Hàn, Thái, Indonesia, Tây Ban Nha, Bồ Đào Nha, Pháp, Đức, Ý, Hà Lan, Thụy Điển, Thổ Nhĩ Kỳ, Nga, Ả Rập và Do Thái. Với ngôn ngữ khác, chữ chạy theo tốc độ của bạn khi bạn nói và đợi khi bạn ngừng.

VỪA ĐỌC VỪA QUAY
Bằng camera trước hoặc sau. Chữ không bao giờ có trong video và không có hình mờ. Mỗi lần quay đều được lưu trên điện thoại. Quay dọc hay quay ngang, chữ luôn nằm sát ống kính.

MANG THEO KỊCH BẢN
Viết, dán hoặc mở tệp Word, PowerPoint, OpenDocument, RTF hay văn bản. PowerPoint mang theo ghi chú của người nói. Bạn cũng có thể chia sẻ văn bản từ ứng dụng khác sang YapScroll.

THEO CÁCH BẠN ĐỌC
Cỡ chữ, tốc độ theo số từ mỗi phút, đếm ngược và chữ lật ngược cho máy nhắc chữ bằng kính.

MIỄN PHÍ, HOẶC KHÔNG GIỚI HẠN
Luyện tập và quay với tốc độ cố định miễn phí, bao nhiêu lần cũng được. Ba lần quay mỗi tuần với “Theo giọng nói” cũng vậy. YapScroll Pro bỏ giới hạn: theo tháng, theo năm hoặc trả một lần.
Không cần tài khoản, không quảng cáo."""),
"id": ("Teleprompter", "Naskahmu ada di bawah kamera dan mengikuti suaramu saat merekam.",
"""Tatap lensa dan bicara saja. YapScroll menaruh naskahmu tepat di bawah kamera dan menggerakkannya mengikuti suaramu saat kamu merekam.

MENGIKUTI SUARAMU
Kamu membaca, kata-katanya ikut bergerak. Kamu berhenti, kata-katanya menunggu. Lompati satu baris atau ucapkan dengan caramu sendiri, naskahnya menemukanmu lagi. Tanpa mengatur kecepatan, tanpa remote.

DI PONSELMU, BUKAN DI CLOUD
Suaramu dikenali di ponsel itu sendiri. Tidak ada suara atau kata yang dikirim ke mana pun. File suara diunduh sekali, setelah itu bisa dipakai tanpa koneksi.
Mengikuti bahasa Indonesia, Inggris, Arab, Mandarin, Jepang, Korea, Thai, Vietnam, Spanyol, Portugis, Prancis, Jerman, Italia, Belanda, Swedia, Turki, Rusia, dan Ibrani. Dalam bahasa lain, teks bergerak sesuai kecepatanmu saat kamu bicara dan menunggu saat kamu berhenti.

MEREKAM SAMBIL MEMBACA
Dengan kamera depan atau belakang. Teks tidak pernah muncul di video dan tidak ada watermark. Setiap rekaman disimpan di ponselmu. Tegak atau mendatar, teks selalu ada di dekat lensa.

BAWA NASKAHMU
Tulis, tempel, atau buka file Word, PowerPoint, OpenDocument, RTF, atau teks. PowerPoint membawa catatan pembicaranya. Kamu juga bisa membagikan teks ke YapScroll dari aplikasi lain.

SESUAI CARAMU MEMBACA
Ukuran teks, kecepatan dalam kata per menit, hitung mundur, dan teks cermin untuk teleprompter kaca.

GRATIS, ATAU TANPA BATAS
Latihan dan merekam dengan kecepatan tetap gratis, sesering yang kamu mau. Tiga rekaman per minggu dengan “Ikuti suara” juga gratis. YapScroll Pro menghapus batasnya: bulanan, tahunan, atau sekali bayar.
Tanpa akun dan tanpa iklan."""),
"th": ("เทเลพรอมป์เตอร์", "สคริปต์อยู่ใต้กล้องและเลื่อนตามเสียงพูดของคุณขณะถ่ายวิดีโอ",
"""มองเลนส์แล้วพูดได้เลย YapScroll วางสคริปต์ไว้ใต้กล้องพอดี และเลื่อนไปตามเสียงของคุณขณะถ่าย

เลื่อนตามเสียงพูด
คุณอ่าน คำก็เลื่อนไปด้วย คุณหยุด คำก็รอ ข้ามบรรทัดหรือพูดในแบบของคุณ สคริปต์ก็หาคุณเจออีกครั้ง ไม่ต้องตั้งความเร็ว ไม่ต้องใช้รีโมต

อยู่ในมือถือ ไม่ใช่บนคลาวด์
การจดจำเสียงทำงานในมือถือเอง ไม่มีเสียงหรือคำใดถูกส่งออกไป ดาวน์โหลดไฟล์เสียงครั้งเดียว แล้วใช้ได้โดยไม่ต้องเชื่อมต่อ
รองรับภาษาไทย อังกฤษ จีน ญี่ปุ่น เกาหลี เวียดนาม อินโดนีเซีย สเปน โปรตุเกส ฝรั่งเศส เยอรมัน อิตาลี ดัตช์ สวีเดน ตุรกี รัสเซีย อาหรับ และฮีบรู ส่วนภาษาอื่น ข้อความจะเลื่อนตามความเร็วของคุณขณะพูด และรอเมื่อคุณหยุด

ถ่ายไปพร้อมอ่าน
ใช้ได้ทั้งกล้องหน้าและกล้องหลัง ข้อความไม่ปรากฏในวิดีโอ และไม่มีลายน้ำ ทุกเทกบันทึกไว้ในมือถือของคุณ ถ่ายแนวตั้งหรือแนวนอน ข้อความก็อยู่ใกล้เลนส์เสมอ

นำสคริปต์ของคุณมา
เขียน วาง หรือเปิดไฟล์ Word, PowerPoint, OpenDocument, RTF หรือไฟล์ข้อความ PowerPoint นำบันทึกย่อของผู้บรรยายมาด้วย และแชร์ข้อความจากแอปอื่นมาที่ YapScroll ได้

ตั้งค่าในแบบที่คุณอ่าน
ขนาดตัวอักษร ความเร็วเป็นคำต่อนาที นับถอยหลัง และข้อความกลับด้านสำหรับเทเลพรอมป์เตอร์แบบกระจก

ฟรี หรือไม่จำกัด
ซ้อมและถ่ายด้วยความเร็วคงที่ได้ฟรี กี่ครั้งก็ได้ ถ่ายด้วย “ตามเสียงพูด” ฟรีสัปดาห์ละสามครั้ง YapScroll Pro ปลดขีดจำกัด เลือกได้ทั้งรายเดือน รายปี หรือจ่ายครั้งเดียว
ไม่ต้องมีบัญชี ไม่มีโฆษณา"""),
"ar": ("ملقّن يتبع صوتك", "نصك تحت الكاميرا مباشرة ويتحرك مع صوتك أثناء التصوير.",
"""انظر إلى العدسة وتحدث فحسب. يضع YapScroll نصك تحت الكاميرا مباشرة ويحركه مع صوتك أثناء التصوير.

يتبع صوتك
تقرأ فتتحرك الكلمات معك، وتتوقف فتنتظرك. تخطَّ سطرًا أو قلها بطريقتك، وسيجدك النص من جديد. لا سرعة تضبطها ولا جهاز تحكم.

على هاتفك لا في السحابة
يتم التعرف على صوتك في الهاتف نفسه، ولا يُرسل أي صوت أو كلمة إلى أي مكان. تُنزَّل ملفات الصوت مرة واحدة، ثم يعمل دون اتصال.
يتبعك بالعربية والإنجليزية والإسبانية والبرتغالية والفرنسية والألمانية والإيطالية والهولندية والسويدية والتركية والروسية والعبرية واليابانية والكورية والصينية والتايلاندية والفيتنامية والإندونيسية. وفي أي لغة أخرى يتحرك النص بسرعتك وأنت تتحدث وينتظر حين تتوقف.

صوّر وأنت تقرأ
بالكاميرا الأمامية أو الخلفية. لا يظهر النص في الفيديو أبدًا ولا توجد علامة مائية. تُحفظ كل لقطة على هاتفك. عموديًا أو أفقيًا، يبقى النص دائمًا بجانب العدسة.

أحضر نصك
اكتبه أو الصقه أو افتح ملف Word أو PowerPoint أو OpenDocument أو RTF أو ملفًا نصيًا. يجلب PowerPoint ملاحظات المتحدث. ويمكنك أيضًا مشاركة نص مع YapScroll من تطبيق آخر.

كما تحب أن تقرأ
حجم النص، والسرعة بعدد الكلمات في الدقيقة، والعد التنازلي، ونص معكوس للملقن الزجاجي.

مجانًا أو بلا حدود
التدريب والتصوير بسرعة ثابتة مجانيان كما تشاء، وكذلك ثلاث لقطات أسبوعيًا مع «اتباع الصوت». يزيل YapScroll Pro الحد: شهريًا أو سنويًا أو بدفعة واحدة.
بلا حساب وبلا إعلانات."""),
"iw-IL": ("טלפרומפטר", "הטקסט שלך נמצא מתחת למצלמה וזז לפי הקול שלך בזמן הצילום.",
"""להסתכל לעדשה ופשוט לדבר. YapScroll שם את הטקסט ממש מתחת למצלמה ומזיז אותו יחד עם הקול שלך בזמן הצילום.

הולך אחרי הקול שלך
קוראים, והמילים זזות איתך. עוצרים, והן מחכות. מדלגים על שורה או אומרים את זה אחרת, והטקסט מוצא אותך שוב. בלי לכוון מהירות ובלי שלט.

בטלפון שלך, לא בענן
הקול מזוהה בטלפון עצמו. שום צליל ושום מילה לא נשלחים לשום מקום. קובצי הדיבור יורדים פעם אחת, ואחר כך הכול עובד בלי חיבור.
הוא עוקב בעברית, אנגלית, ספרדית, פורטוגזית, צרפתית, גרמנית, איטלקית, הולנדית, שוודית, טורקית, רוסית, ערבית, יפנית, קוריאנית, סינית, תאית, וייטנאמית ואינדונזית. בכל שפה אחרת הטקסט זז בקצב שלך בזמן הדיבור ומחכה כשעוצרים.

מצלמים תוך כדי קריאה
במצלמה הקדמית או האחורית. הטקסט אף פעם לא מופיע בסרטון ואין סימן מים. כל צילום נשמר בטלפון. לאורך או לרוחב, הטקסט תמיד ליד העדשה.

מביאים את הטקסט
כותבים, מדביקים או פותחים קובץ Word‏, PowerPoint‏, OpenDocument‏, RTF או טקסט. PowerPoint מביא את הערות הדובר. אפשר גם לשתף טקסט אל YapScroll מאפליקציה אחרת.

כמו שנוח לך לקרוא
גודל הטקסט, מהירות במילים לדקה, ספירה לאחור וטקסט הפוך לטלפרומפטר זכוכית.

בחינם, או בלי הגבלה
תרגול וצילום במהירות קבועה הם בחינם, כמה שרוצים. כך גם שלושה צילומים בשבוע במצב ״לפי הקול״. YapScroll Pro מסיר את ההגבלה: לפי חודש, לפי שנה או בתשלום אחד.
בלי חשבון ובלי פרסומות."""),
}
# The words under which Google Play sells it, and the note with a new version.
P = {
"en-US": ("Follow voice in every take, without a weekly limit.", "First version."), "de-DE": ("Stimme folgen in jeder Aufnahme, ohne Wochenlimit.", "Erste Version."),
"fr-FR": ("Suivre la voix dans chaque prise, sans limite par semaine.", "Première version."), "es-ES": ("Seguir voz en cada toma, sin límite semanal.", "Primera versión."),
"it-IT": ("Segui voce in ogni ripresa, senza limite settimanale.", "Prima versione."), "pt-BR": ("Seguir voz em cada gravação, sem limite semanal.", "Primeira versão."),
"nl-NL": ("Stem volgen in elke opname, zonder weeklimiet.", "Eerste versie."), "sv-SE": ("Följ rösten i varje tagning, utan veckogräns.", "Första versionen."),
"da-DK": ("Følg stemmen i hver optagelse, uden ugentlig grænse.", "Første version."), "no-NO": ("Følg stemmen i hvert opptak, uten ukentlig grense.", "Første versjon."),
"pl-PL": ("Za głosem w każdym ujęciu, bez tygodniowego limitu.", "Pierwsza wersja."), "tr-TR": ("Her çekimde Sesi takip et, haftalık sınır yok.", "İlk sürüm."),
"ja-JP": ("「声に合わせる」を撮影のたびに、週の回数制限なしで。", "最初のバージョンです。"), "ko-KR": ("모든 촬영에서 목소리 따라가기, 주간 제한 없이.", "첫 번째 버전입니다."),
"zh-CN": ("每次录制都可跟随声音，没有每周限制。", "第一个版本。"), "zh-TW": ("每次錄影都可跟隨聲音，沒有每週限制。", "第一個版本。"),
"uk": ("Режим «За голосом» у кожному дублі, без тижневого обмеження.", "Перша версія."), "ru-RU": ("«За голосом» в каждом дубле, без недельного ограничения.", "Первая версия."),
"cs-CZ": ("Podle hlasu v každém záběru, bez týdenního limitu.", "První verze."), "sk": ("Podľa hlasu v každom zábere, bez týždenného limitu.", "Prvá verzia."),
"fi-FI": ("Seuraa ääntä jokaisessa otoksessa, ilman viikkorajaa.", "Ensimmäinen versio."), "hu-HU": ("Hangkövetés minden felvételen, heti korlát nélkül.", "Első verzió."),
"ro": ("După voce în fiecare filmare, fără limită pe săptămână.", "Prima versiune."), "el-GR": ("«Με τη φωνή» σε κάθε λήψη, χωρίς εβδομαδιαίο όριο.", "Πρώτη έκδοση."),
"hr": ("Prati glas u svakoj snimci, bez tjednog ograničenja.", "Prva verzija."), "vi": ("Theo giọng nói trong mọi lần quay, không giới hạn mỗi tuần.", "Phiên bản đầu tiên."),
"id": ("Ikuti suara di setiap rekaman, tanpa batas mingguan.", "Versi pertama."), "th": ("ตามเสียงพูดได้ทุกเทก ไม่จำกัดต่อสัปดาห์", "เวอร์ชันแรก"),
"ar": ("اتباع الصوت في كل لقطة، بلا حد أسبوعي.", "الإصدار الأول."), "iw-IL": ("לפי הקול בכל צילום, בלי הגבלה שבועית.", "הגרסה הראשונה."),
}
SAME = {"en-GB": "en-US", "es-419": "es-ES"}
out = {}
for k, (title, _, full) in L.items():
    # The window over other apps stands second, after the voice.
    short, head, first, rest = F[k]
    parts = full.split("\n\n"); parts.insert(2, f"{head}\n{first} {rest}" if k not in ("ja-JP", "zh-CN", "zh-TW") else f"{head}\n{first}{rest}"); full = "\n\n".join(parts)
    assert len(T + title) <= 30 and len(short) <= 80 and len(full) <= 4000 and len(P[k][0]) <= 80, (k, len(T + title), len(short), len(full), len(P[k][0]))
    assert len(first) <= 500 and "\u2014" not in full + short and "YapCam" not in full + short and "iPhone" not in full
    out[k] = {"title": T + title, "shortDescription": short, "fullDescription": full, "releaseNotes": P[k][1], "updateNotes": first, "product": {"title": "YapScroll Pro", "description": P[k][0]}}
for k, v in SAME.items():
    out[k] = out[v]
pathlib.Path(__file__).with_name("listing.json").write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n")
print(len(out), "languages; full texts of", min(len(v["fullDescription"]) for v in out.values()), "to", max(len(v["fullDescription"]) for v in out.values()), "characters")
