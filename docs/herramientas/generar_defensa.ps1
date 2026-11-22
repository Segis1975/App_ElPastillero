# Genera docs\defensa_proyecto.docx: guion de defensa en texto, para leer en voz alta.
#
# Uso:
#   powershell -NoProfile -ExecutionPolicy Bypass -File docs\herramientas\generar_defensa.ps1
#
# El documento no lleva tablas, ni capturas, ni indice automatico: solo portada,
# instrucciones y el texto que se lee, con parrafos cortos y letra grande.
# Requiere Microsoft Word instalado.

param(
    [string]$Docx = '',
    [switch]$SinPdf
)

$ErrorActionPreference = 'Stop'

$raiz = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$docs = Join-Path $raiz 'docs'
if (-not $Docx) { $Docx = Join-Path $docs 'defensa_proyecto.docx' }
$Pdf = [System.IO.Path]::ChangeExtension($Docx, '.pdf')

# Colores de Word en formato BGR.
$C_VERDE = 3308846        # #2E7D32
$C_VERDE_OSCURO = 2121243 # #1B5E20
$C_TEXTO = 2042399        # #1F2A1F
$C_GRIS = 6253407         # #5F6B5F
$C_AMBAR = 2468089        # #F9A825

$yaCorriendo = [bool](Get-Process WINWORD -ErrorAction SilentlyContinue)
$word = $null
$doc = $null

try {
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0
    $word.ScreenUpdating = $false
    $word.Options.CheckSpellingAsYouType = $false
    $word.Options.CheckGrammarAsYouType = $false

    $doc = $word.Documents.Add()

    function cm([double]$v) { return $word.CentimetersToPoints($v) }

    # -------------------------------------------------------------- estilos
    $normal = $doc.Styles.Item(-1)
    $normal.Font.Name = 'Calibri'
    $normal.Font.Size = 13
    $normal.Font.Color = $C_TEXTO
    $normal.ParagraphFormat.SpaceBefore = 0
    $normal.ParagraphFormat.SpaceAfter = 9
    $normal.ParagraphFormat.LineSpacingRule = 0
    $normal.ParagraphFormat.Alignment = 0

    $h1 = $doc.Styles.Item(-2)
    $h1.Font.Name = 'Calibri'
    $h1.Font.Size = 20
    $h1.Font.Bold = -1
    $h1.Font.Color = $C_VERDE
    $h1.ParagraphFormat.Alignment = 0
    $h1.ParagraphFormat.SpaceBefore = 0
    $h1.ParagraphFormat.SpaceAfter = 12
    $h1.ParagraphFormat.KeepWithNext = -1
    $b1 = $h1.ParagraphFormat.Borders.Item(-3)
    $b1.LineStyle = 1
    $b1.LineWidth = 8
    $b1.Color = $C_AMBAR

    $h2 = $doc.Styles.Item(-3)
    $h2.Font.Name = 'Calibri'
    $h2.Font.Size = 12
    $h2.Font.Bold = -1
    $h2.Font.Color = $C_GRIS
    $h2.Font.AllCaps = 0
    $h2.ParagraphFormat.Alignment = 0
    $h2.ParagraphFormat.SpaceBefore = 16
    $h2.ParagraphFormat.SpaceAfter = 6
    $h2.ParagraphFormat.KeepWithNext = -1

    # -------------------------------------------------------------- pagina
    $ps = $doc.PageSetup
    $ps.PaperSize = 7
    $ps.TopMargin = cm(2.4)
    $ps.BottomMargin = cm(2.1)
    $ps.LeftMargin = cm(2.6)
    $ps.RightMargin = cm(2.6)
    $ps.HeaderDistance = cm(1.1)
    $ps.FooterDistance = cm(0.9)
    $ps.DifferentFirstPageHeaderFooter = -1

    # -------------------------------------------------------------- ayudas
    # En Word, Paragraphs.Add() devuelve un parrafo cuyo Range abarca todo el
    # documento: asignarle texto borraria el contenido anterior. Por eso se
    # escribe siempre al final con InsertAfter sobre un rango colapsado.
    $script:fin = $doc.Content
    $script:fin.Collapse(0)

    function NuevoParrafo([string]$texto, $estilo = $null) {
        $script:fin.InsertAfter($texto + "`r")
        $p = $doc.Paragraphs.Item($doc.Paragraphs.Count - 1)
        if ($null -ne $estilo) { $p.Range.Style = $estilo }
        $script:fin = $doc.Content
        $script:fin.Collapse(0)
        return $p
    }

    function H1([string]$texto, [switch]$NuevaPagina) {
        $p = NuevoParrafo $texto $doc.Styles.Item(-2)
        if ($NuevaPagina) { $p.Range.ParagraphFormat.PageBreakBefore = -1 }
        return $p
    }

    function H2([string]$texto) { return NuevoParrafo $texto $doc.Styles.Item(-3) }

    function Nota([string]$texto) {
        $p = NuevoParrafo $texto
        $p.Range.Font.Size = 10.5
        $p.Range.Font.Italic = -1
        $p.Range.Font.Color = $C_GRIS
        $p.Range.ParagraphFormat.SpaceAfter = 8
        [void]$p
    }

    function Bloque([string]$tiempo, [string]$titulo) {
        $p = NuevoParrafo ($tiempo + '   ' + $titulo)
        $p.Range.Style = $doc.Styles.Item(-3)
        $p.Range.Font.Size = 12
        $p.Range.Font.Bold = -1
        $p.Range.Font.Color = $C_VERDE_OSCURO
        $p.Range.ParagraphFormat.SpaceBefore = 18
        $p.Range.ParagraphFormat.SpaceAfter = 8
        $p.Range.ParagraphFormat.KeepWithNext = -1
        [void]$p
    }

    # Parrafo que se lee: la primera palabra va en negrita como punto de apoyo.
    function Frase([string]$inicio, [string]$resto) {
        $texto = $inicio
        if ($resto -ne '') { $texto = $inicio + ' ' + $resto }
        $p = NuevoParrafo $texto
        $r = $p.Range
        $r.SetRange($r.Start, $r.Start + $inicio.Length)
        $r.Font.Bold = -1
        $p.Range.ParagraphFormat.SpaceAfter = 9
        [void]$p
    }

    function Pregunta([string]$texto) {
        $p = NuevoParrafo $texto
        $p.Range.Font.Size = 12
        $p.Range.Font.Bold = -1
        $p.Range.Font.Color = $C_VERDE_OSCURO
        $p.Range.ParagraphFormat.SpaceBefore = 10
        $p.Range.ParagraphFormat.SpaceAfter = 2
        $p.Range.ParagraphFormat.KeepWithNext = -1
        [void]$p
    }

    function Respuesta([string]$texto) {
        $p = NuevoParrafo $texto
        $p.Range.Font.Size = 12
        $p.Range.ParagraphFormat.LeftIndent = cm(0.6)
        $p.Range.ParagraphFormat.SpaceAfter = 10
        [void]$p
    }

    function Vineta([string]$texto) {
        $p = NuevoParrafo ([char]0x2022 + '  ' + $texto)
        $p.Range.Font.Size = 12
        $p.Range.ParagraphFormat.LeftIndent = cm(0.8)
        $p.Range.ParagraphFormat.FirstLineIndent = cm(-0.45)
        $p.Range.ParagraphFormat.SpaceAfter = 6
        [void]$p
    }

    function SaltoPagina {
        $p = NuevoParrafo ''
        $p.Range.Font.Size = 1
        $p.Range.ParagraphFormat.SpaceBefore = 0
        $p.Range.ParagraphFormat.SpaceAfter = 0
        $p.Range.ParagraphFormat.LineSpacingRule = 0
        $p.Range.ParagraphFormat.PageBreakBefore = -1
    }

    # ================================================================== PORTADA
    $p = NuevoParrafo 'PMDM  ·  1.ª EVALUACIÓN  ·  CURSO 2026-27'
    $p.Range.Font.Size = 10.5
    $p.Range.Font.Bold = -1
    $p.Range.Font.Color = $C_GRIS
    $p.Range.Font.Spacing = 1.2
    $p.Range.ParagraphFormat.Alignment = 1
    $p.Range.ParagraphFormat.SpaceBefore = cm(3.2)
    $p.Range.ParagraphFormat.SpaceAfter = 0

    $p = NuevoParrafo 'El Pastillero'
    $p.Range.Font.Size = 44
    $p.Range.Font.Bold = -1
    $p.Range.Font.Color = $C_VERDE
    $p.Range.ParagraphFormat.Alignment = 1
    $p.Range.ParagraphFormat.SpaceBefore = cm(0.8)
    $p.Range.ParagraphFormat.SpaceAfter = 0

    $p = NuevoParrafo 'Guion para exponer en clase'
    $p.Range.Font.Size = 21
    $p.Range.Font.Color = $C_TEXTO
    $p.Range.ParagraphFormat.Alignment = 1
    $p.Range.ParagraphFormat.SpaceBefore = 2
    $p.Range.ParagraphFormat.SpaceAfter = 4

    $p = NuevoParrafo 'Texto para leer en voz alta'
    $p.Range.Font.Size = 13
    $p.Range.Font.Italic = -1
    $p.Range.Font.Color = $C_GRIS
    $p.Range.ParagraphFormat.Alignment = 1
    $p.Range.ParagraphFormat.SpaceAfter = cm(1.4)

    $p = NuevoParrafo ''
    $p.Range.ParagraphFormat.Alignment = 1
    $p.Range.ParagraphFormat.SpaceAfter = cm(1.1)
    $b = $p.Range.ParagraphFormat.Borders.Item(-3)
    $b.LineStyle = 1
    $b.LineWidth = 18
    $b.Color = $C_AMBAR

    $meta = @(
        'Sergio Manzanera Pérez',
        '2.º DAM  ·  IES Claudio Moyano',
        'Noviembre de 2026'
    )
    foreach ($lineaMeta in $meta) {
        $p = NuevoParrafo $lineaMeta
        $p.Range.ParagraphFormat.Alignment = 1
        $p.Range.ParagraphFormat.SpaceAfter = 4
        $p.Range.Font.Size = 11.5
    }

    SaltoPagina

    # ================================================================== INSTRUCCIONES
    $p = NuevoParrafo 'Cómo usar este guion'
    $p.Range.Font.Size = 18
    $p.Range.Font.Bold = -1
    $p.Range.Font.Color = $C_VERDE
    $p.Range.ParagraphFormat.SpaceAfter = 10

    Nota 'Lee solo el texto negro. El texto gris son indicaciones para ti: no se lee en voz alta.'
    Nota 'Cada bloque empieza con un tiempo aproximado. Si te retrasas, no pasa nada. Puedes saltar el bloque marcado como «si hay prisa».'
    Nota 'Los párrafos son cortos a propósito. Respira al final de cada uno.'
    Nota 'Antes de empezar, abre la aplicación y déjala en la pantalla de acceso.'
    Nota 'No hace falta memorizar nada. Si te pierdes, mira el título del bloque y sigue.'

    # ================================================================== GUION
    H1 'Guion de la exposición' -NuevaPagina | Out-Null

    Bloque '0:00' 'Saludo y presentación'
    Frase 'Buenos' 'días. Me llamo Sergio y voy a presentar mi proyecto de PMDM: una aplicación para Android que se llama El Pastillero.'
    Frase 'El' 'Pastillero ayuda a organizar la medicación. Apunta qué medicamentos tomamos, cuántas pastillas nos quedan, qué tomas hemos hecho y qué citas médicas tenemos.'
    Frase 'Está' 'hecha en Java. Funciona sin internet y guarda todo en el propio teléfono.'

    Bloque '0:40' 'Qué voy a enseñar'
    Frase 'Primero' 'enseño la aplicación funcionando, paso a paso. Después explico tres cosas técnicas: las bases de datos, el trabajo en segundo plano y los idiomas. Termino con lo que he aprendido.'
    Frase 'La' 'aplicación tiene once pantallas.'

    Bloque '1:00' 'Abrir la aplicación'
    Frase 'Esta' 'es la pantalla de acceso. El usuario escribe su correo y su contraseña.'
    Frase 'Para' 'no perder tiempo, pulso el texto de ayuda. Rellena una cuenta de prueba: sergio@pastillero.es, contraseña 1234.'
    Frase 'Pulso' 'Entrar.'
    Frase 'Ya' 'estoy dentro. Esta es la pantalla de inicio. Arriba me saluda: «Hola, Sergio».'
    Frase 'Debajo' 'hay un resumen de hoy: cien unidades, seis medicamentos, uno con stock bajo y cero tomas pendientes.'
    Frase 'Estos' 'números no están escritos a mano. Los calcula la aplicación con los datos guardados.'

    Bloque '2:00' 'El menú'
    Frase 'Arriba' 'a la izquierda está el menú. Lo abro.'
    Frase 'Tiene' 'siete entradas: Inicio, Medicamentos, Tomas, Citas, Mi lista, Ajustes y Acerca de.'
    Frase 'Todas' 'las pantallas están conectadas. Puedo entrar y volver sin perder datos.'

    Bloque '2:30' 'Medicamentos'
    Frase 'Entro' 'en Medicamentos.'
    Frase 'Cada' 'medicamento aparece en una tarjeta con su nombre, su dosis y su stock.'
    Frase 'Busco' '«ibu» y la lista se queda solo con Ibuprofeno.'
    Frase 'También' 'puedo ordenar. Elijo «Por stock» y veo primero los que menos quedan.'
    Frase 'Esta' 'pantalla usa una lista especial, RecyclerView. Solo dibuja las tarjetas que se ven. Por eso va rápida.'

    Bloque '3:15' 'La ficha'
    Frase 'Toco' 'Paracetamol y abro su ficha.'
    Frase 'Aquí' 'veo el principio activo, la dosis, el stock y las tomas de este medicamento.'
    Frase 'Abajo' 'hay un interruptor para añadirlo a mi lista personal. Si lo pulso, se guarda al momento.'

    Bloque '3:45' 'Editar'
    Frase 'Pulso' 'el lápiz de arriba.'
    Frase 'Este' 'es el formulario de edición. Tiene campos de texto, un desplegable, una barra de valoración, un interruptor y botones de opción.'
    Frase 'Pulso' '«Elegir fecha y hora». Aparece un calendario y un reloj. Esto es un diálogo. Lo cancelo.'
    Frase 'Si' 'giro el teléfono, los datos del formulario no se pierden.'

    Bloque '4:30' 'Tomas y stock'
    Frase 'Voy' 'a Tomas.'
    Frase 'Aquí' 'está la toma de esta mañana, ya marcada como tomada.'
    Frase 'La' 'desmarco. El stock de Paracetamol sube una unidad.'
    Frase 'La' 'vuelvo a marcar. El stock baja una unidad.'
    Frase 'Marcar' 'la toma y descontar el stock se hace a la vez. Y el stock nunca baja de cero.'

    Bloque '5:15' 'Citas'
    Frase 'Voy' 'a Citas.'
    Frase 'Hay' 'dos citas médicas. Cada una tiene fecha, hora y médico.'
    Frase 'Si' 'añado una cita, uso el mismo diálogo de fecha y hora.'

    Bloque '5:40' 'Mi lista y cambio de usuario'
    Frase 'Voy' 'a Mi lista. Están los dos medicamentos que he marcado como favoritos, con una nota mía en cada uno.'
    Frase 'Ahora' 'cambio de usuario, porque quiero enseñar una cosa importante.'
    Frase 'Entro' 'en Ajustes, cierro sesión y entro con ana@pastillero.es. La contraseña también es 1234.'
    Frase 'Ana' 'tiene la lista vacía. Cada usuario tiene sus propios datos.'

    Bloque '6:30' 'Ajustes'
    Frase 'En' 'Ajustes puedo cambiar el tamaño de la letra. Subo la barra y la pantalla se vuelve a dibujar con letra más grande.'
    Frase 'También' 'puedo elegir tema claro, oscuro o el del sistema. Y puedo borrar mi cuenta.'

    Bloque '7:00' 'Inglés'
    Frase 'La' 'aplicación está en español y en inglés.'
    Frase 'Cambio' 'el idioma del teléfono y la app se ve en inglés.'
    Frase 'Todos' 'los textos están en un archivo de textos. Hay 185 textos en cada idioma.'

    Bloque '7:30' 'Las dos bases de datos'
    Frase 'Ahora' 'explico la parte técnica, con palabras sencillas.'
    Frase 'La' 'aplicación guarda los datos en dos bases de datos locales.'
    Frase 'La' 'primera es Room. Guarda los medicamentos y las tomas. Es como una libreta con dos listas: una de medicamentos y otra de tomas. Cada toma sabe a qué medicamento pertenece.'
    Frase 'Si' 'borro un medicamento, sus tomas se borran también. Eso se llama borrado en cascada.'
    Frase 'La' 'segunda es SQLite. Guarda los usuarios, la lista personal y las citas.'
    Frase '¿Por' 'qué dos? Porque cada una sirve para una cosa. Room es mejor para la relación entre medicamento y tomas. SQLite es la que pide el enunciado para usuarios, favoritos y citas.'
    Frase 'Las' 'dos bases están conectadas por el número del medicamento.'

    Bloque '8:30' 'El hilo de trabajo'
    Frase 'La' 'aplicación nunca consulta la base de datos en el hilo principal.'
    Frase 'El' 'hilo principal es el que dibuja la pantalla. Si lo ocupamos, la aplicación se queda congelada.'
    Frase 'Por' 'eso hay un hilo aparte para la base de datos. Cuando termina, devuelve el resultado al hilo principal.'
    Frase 'Así' 'la pantalla nunca se bloquea.'

    Bloque '9:00' 'Seguridad y detalles'
    Frase 'Las' 'contraseñas no se guardan tal cual. Se guarda un código, un hash. Así nadie ve la contraseña aunque mire la base de datos.'
    Frase 'Solo' 'la pantalla de acceso se puede abrir desde fuera. Las demás son privadas.'
    Frase 'La' 'aplicación no pide ningún permiso y funciona sin internet.'

    Bloque '9:30' 'Cierre'
    Frase 'Para' 'terminar. El Pastillero no es una maqueta. Se instala, se usa de principio a fin y los datos siguen ahí cuando cierro y abro la aplicación.'
    Frase 'He' 'aprendido a separar la pantalla de los datos, a no bloquear la aplicación y a documentar lo que entrego.'
    Frase 'El' 'proyecto está en GitHub, con dos manuales en PDF y quince capturas.'
    Frase 'Gracias' 'por escuchar. ¿Tenéis alguna pregunta?'

    # ================================================================== PREGUNTAS
    H1 'Si te preguntan' -NuevaPagina | Out-Null
    Nota 'Respuestas cortas. Di una o dos frases y para. No hace falta explicarlo todo.'

    Pregunta '1. ¿Por qué dos bases de datos?' | Out-Null
    Respuesta 'Porque cada una sirve para una cosa. Room guarda los medicamentos y las tomas. SQLite guarda los usuarios, la lista personal y las citas.' | Out-Null

    Pregunta '2. ¿Qué pasa si borras un medicamento?' | Out-Null
    Respuesta 'Se borran también sus tomas. Eso es el borrado en cascada.' | Out-Null

    Pregunta '3. ¿Cómo evitas que la aplicación se congele?' | Out-Null
    Respuesta 'Las consultas van a un hilo aparte. La pantalla no espera a la base de datos.' | Out-Null

    Pregunta '4. ¿Por qué un solo hilo de trabajo?' | Out-Null
    Respuesta 'Para que las consultas no se mezclen. Para esta aplicación es suficiente.' | Out-Null

    Pregunta '5. ¿Las contraseñas son seguras?' | Out-Null
    Respuesta 'No guardo la contraseña, guardo un hash. Para una práctica está bien. En una aplicación real usaría algo más fuerte, con sal.' | Out-Null

    Pregunta '6. ¿Cómo sabes que cada usuario ve sus datos?' | Out-Null
    Respuesta 'La lista personal guarda el usuario y el medicamento. Sergio tiene dos y Ana ninguna.' | Out-Null

    Pregunta '7. ¿Qué pasa al girar la pantalla?' | Out-Null
    Respuesta 'La pantalla se vuelve a crear, pero guardo el estado. Los datos del formulario no se pierden.' | Out-Null

    Pregunta '8. ¿Cómo cambias el idioma?' | Out-Null
    Respuesta 'Hay dos archivos de textos: uno en español y otro en inglés. Android elige el del teléfono.' | Out-Null

    Pregunta '9. ¿Cómo se descuenta el stock?' | Out-Null
    Respuesta 'Al marcar la toma, resto la cantidad. Si no hay suficiente, se queda en cero. Al desmarcar, la devuelvo.' | Out-Null

    Pregunta '10. ¿La aplicación necesita internet?' | Out-Null
    Respuesta 'No. No pide permisos y todo está guardado en el teléfono.' | Out-Null

    Pregunta '11. ¿Por qué RecyclerView y no una lista normal?' | Out-Null
    Respuesta 'Porque solo dibuja las tarjetas que se ven. Va más rápido.' | Out-Null

    Pregunta '12. ¿Por qué Java y no Kotlin?' | Out-Null
    Respuesta 'Es el lenguaje del módulo y quería practicarlo bien antes de pasar a Kotlin.' | Out-Null

    Pregunta '13. ¿Qué te costó más?' | Out-Null
    Respuesta 'Que los datos del formulario no se perdieran al girar el teléfono.' | Out-Null

    Pregunta '14. ¿Qué mejorarías?' | Out-Null
    Respuesta 'Avisos para las tomas, una sola operación para la toma y el stock, y pruebas automáticas.' | Out-Null

    Pregunta '15. ¿Qué limitaciones tiene?' | Out-Null
    Respuesta 'No avisa sola, no se sincroniza entre teléfonos y el hash no lleva sal. Es una aplicación local.' | Out-Null

    # ================================================================== CHULETA
    H1 'Chuleta para el día de la exposición' -NuevaPagina | Out-Null
    Nota 'Esto no se lee. Se mira antes de empezar.'

    Vineta 'Abre la aplicación y déjala en la pantalla de acceso.' | Out-Null
    Vineta 'Lleva este guion en papel, con letra grande.' | Out-Null
    Vineta 'Habla despacio. Una idea por frase.' | Out-Null
    Vineta 'Si algo falla, no te disculpes mucho. Pasa a la siguiente pantalla y sigue.' | Out-Null
    Vineta 'Si no entiendes una pregunta, di: «¿Puedes repetirla, por favor?».' | Out-Null
    Vineta 'No hace falta decirlo todo. Mejor poco y claro.' | Out-Null
    Vineta 'Termina siempre con: «Gracias. ¿Tenéis alguna pregunta?».' | Out-Null

    # ================================================================== PALABRAS
    H1 'Palabras difíciles' -NuevaPagina | Out-Null
    Nota 'Si te trabas en una palabra, di «mejor dicho» y sigue. Nadie va a notarlo.'

    Vineta 'Room: se dice «rum».' | Out-Null
    Vineta 'SQLite: se dice «ese-cu-eli-te».' | Out-Null
    Vineta 'RecyclerView: se dice «ri-sáikler-viu».' | Out-Null
    Vineta 'CardView: se dice «card-viu».' | Out-Null
    Vineta 'Hash: se dice «jash».' | Out-Null
    Vineta 'Stock: se dice «estoc».' | Out-Null
    Vineta 'Layout: se dice «leiaut».' | Out-Null
    Vineta 'Hilo: es una tarea que el ordenador hace a la vez que otras.' | Out-Null

    # ================================================================== cabecera y pie
    $sec = $doc.Sections.Item(1)
    $sec.PageSetup.DifferentFirstPageHeaderFooter = -1

    $hdr = $sec.Headers.Item(1)
    $hdr.Range.Text = 'El Pastillero  ·  guion para leer en voz alta'
    $hdr.Range.Font.Name = 'Calibri'
    $hdr.Range.Font.Size = 8.5
    $hdr.Range.Font.Color = $C_GRIS
    $hdr.Range.ParagraphFormat.Alignment = 2

    $ftr = $sec.Footers.Item(1)
    $ftr.Range.Text = 'Página '
    $rf = $ftr.Range
    $rf.SetRange($rf.End, $rf.End)
    [void]$doc.Fields.Add($rf, 33)
    $rf = $ftr.Range
    $rf.SetRange($rf.End, $rf.End)
    $rf.InsertAfter(' de ')
    $rf = $ftr.Range
    $rf.SetRange($rf.End, $rf.End)
    [void]$doc.Fields.Add($rf, 26)
    $ftr.Range.Font.Name = 'Calibri'
    $ftr.Range.Font.Size = 8.5
    $ftr.Range.Font.Color = $C_GRIS
    $ftr.Range.ParagraphFormat.Alignment = 1

    $doc.Content.LanguageID = 3082
    $doc.Content.NoProofing = 0

    # ------------------------------------------------------------------ guardar
    $carpeta = Split-Path -Parent ([System.IO.Path]::GetFullPath($Docx))
    if (-not (Test-Path $carpeta)) { New-Item -ItemType Directory -Path $carpeta -Force | Out-Null }
    if (Test-Path $Docx) { Remove-Item $Docx -Force }
    $doc.SaveAs2($Docx, 16)

    if (-not $SinPdf) {
        if (Test-Path $Pdf) { Remove-Item $Pdf -Force }
        $doc.ExportAsFixedFormat($Pdf, 17)
    }

    $paginas = $doc.ComputeStatistics(2)
    $palabras = $doc.ComputeStatistics(0)
    Write-Output ('OK  ' + $Docx + '  (' + [math]::Round((Get-Item $Docx).Length / 1KB, 0) + ' KB, ' + $paginas + ' paginas, ' + $palabras + ' palabras)')
    if (-not $SinPdf -and (Test-Path $Pdf)) {
        Write-Output ('OK  ' + $Pdf + '  (' + [math]::Round((Get-Item $Pdf).Length / 1KB, 0) + ' KB)')
    }
}
finally {
    if ($null -ne $doc) { try { $doc.Close(0) } catch { } }
    if ($null -ne $word) {
        try { $word.ScreenUpdating = $true } catch { }
        if (-not $yaCorriendo) { try { $word.Quit() } catch { } }
        try { [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) } catch { }
    }
    [GC]::Collect()
    [GC]::WaitForPendingFinalizers()
}
