package com.example.ui.documents

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.example.core.designsystem.ClinicalFormatters

/**
 * Assistant officiel des documents A5 du cabinet Dr. LARBI. N & impression Android native.
 * Reproduit fidèlement l'en-tête bilingue FR/AR, le logo MindCare, le filigrane mains+cerveau,
 * le pied de page Mahelma Zéralda et les modèles de texte préremplis éditables pour chaque type.
 */
object DocumentPrinterHelper {

  private const val BRAIN_EMBLEM_FALLBACK_SVG = """
    <svg viewBox="0 0 64 64" width="54" height="54" fill="none" xmlns="http://www.w3.org/2000/svg">
      <circle cx="32" cy="32" r="29" stroke="#165E4B" stroke-width="1.6" stroke-dasharray="6 3"/>
      <path d="M31 15C24 15 19 20 19 26.5C19 28.5 19.7 30.4 20.8 32C19.3 33.8 18.5 36.1 18.8 38.6C19.4 43.3 23.5 47 28.5 47H31V15Z" stroke="#165E4B" stroke-width="2" stroke-linejoin="round"/>
      <path d="M33 15C40 15 45 20 45 26.5C45 28.5 44.3 30.4 43.2 32C44.7 33.8 45.5 36.1 45.2 38.6C44.6 43.3 40.5 47 35.5 47H33V15Z" stroke="#165E4B" stroke-width="2" stroke-linejoin="round"/>
      <path d="M23 25C25.5 24 28 25.5 29 28M22 36C25 35 28 36.5 29 39M41 25C38.5 24 36 25.5 35 28M42 36C39 35 36 36.5 35 39" stroke="#165E4B" stroke-width="1.8" stroke-linecap="round"/>
      <circle cx="26" cy="21" r="1.6" fill="#165E4B"/>
      <circle cx="38" cy="21" r="1.6" fill="#165E4B"/>
      <circle cx="24" cy="41" r="1.6" fill="#165E4B"/>
      <circle cx="40" cy="41" r="1.6" fill="#165E4B"/>
    </svg>
  """

  private const val HANDS_BRAIN_WATERMARK_SVG = """
    <svg viewBox="0 0 360 360" xmlns="http://www.w3.org/2000/svg" fill="none">
      <g opacity="0.11" stroke="#165E4B" fill="#165E4B">
        <path d="M62 175 A118 118 0 0 1 298 175" fill="none" stroke-width="10" stroke-linecap="round" stroke-dasharray="145 26"/>
        <path d="M88 170 A92 92 0 0 1 272 170" fill="none" stroke-width="9" stroke-linecap="round" stroke-dasharray="92 22"/>
        <path d="M180 76 C176 70 166 70 164 78 C162 85 173 93 180 99 C187 93 198 85 196 78 C194 70 184 70 180 76 Z"/>
        <path d="M126 112 C123 108 116 108 115 114 C114 119 121 124 126 128 C131 124 138 119 137 114 C136 108 129 108 126 112 Z"/>
        <path d="M234 112 C231 108 224 108 223 114 C222 119 229 124 234 128 C239 124 246 119 245 114 C244 108 237 108 234 112 Z"/>
        <path d="M175 130 C145 130 124 150 124 176 C124 188 129 198 136 205 C129 213 128 226 135 236 C142 246 156 250 175 248 Z"/>
        <path d="M185 130 C215 130 236 150 236 176 C236 188 231 198 224 205 C231 213 232 226 225 236 C218 246 204 250 185 248 Z"/>
        <path d="M84 205 C96 202 104 218 115 240 C128 265 152 276 173 278 L173 324 L112 314 C96 286 80 245 84 205 Z"/>
        <path d="M276 205 C264 202 256 218 245 240 C232 265 208 276 187 278 L187 324 L248 314 C264 286 280 245 276 205 Z"/>
      </g>
    </svg>
  """

  @Volatile
  private var cachedBrandSvg: String? = null

  private fun resolveBrandSvg(context: Context?): String {
    cachedBrandSvg?.let { return it }
    val loaded = if (context != null) {
      runCatching {
        context.assets.open("marque-certificat.svg").bufferedReader().use { it.readText() }
          .replace("#7bb5ac", "#165E4B", ignoreCase = true)
          .replace("width=\"2000\"", "width=\"54\"")
          .replace("height=\"2000\"", "height=\"54\"")
          .replace("viewBox=\"0 0 1500 1499.999933\"", "viewBox=\"492 488 516 525\"")
      }.getOrNull()
    } else {
      null
    }
    val finalSvg = loaded ?: BRAIN_EMBLEM_FALLBACK_SVG
    cachedBrandSvg = finalSvg
    return finalSvg
  }

  /**
   * Génère automatiquement le texte éditable officiel pour chaque type d'acte
   * à partir des données du dossier patient et des variables saisies.
   */
  fun buildEditableTemplateText(
    docType: String,
    patientLastName: String,
    patientFirstName: String,
    patientAge: Int?,
    birthDateFr: String,
    idDocumentNumber: String,
    mairie: String,
    jours: String,
    joursLettres: String,
    dateDebutFr: String,
    traitement1: String,
    traitement2: String,
    dateConsultationFr: String,
    ordonnanceLines: List<String> = emptyList(),
  ): String {
    val nom = patientLastName.ifBlank { "{{nom}}" }
    val prenom = patientFirstName.ifBlank { "{{prenom}}" }
    val ageStr = patientAge?.toString() ?: "{{age}}"
    val naissanceStr = birthDateFr.ifBlank { "{{date_naissance}}" }

    return when (docType) {
      "bonne_sante_mentale" -> {
        val piece = idDocumentNumber.ifBlank { ".................." }
        val apc = mairie.ifBlank { ".................." }
        """
          Je soussignée, Dr. LARBI. N, Médecin Spécialiste en Psychiatrie et Psychothérapie,
          Certifie avoir reçu et examiné ce jour Mr/Mme/Mlle $nom $prenom, âgé(e) de $ageStr ans, porteur(euse) de la pièce d'identité n° $piece, délivrée par la mairie de $apc.

          Et déclare qu'il/elle ne présente, à l'examen de ce jour, aucun trouble psychique apparent et est apte à assurer ses responsabilités civiles.

          Certificat établi à la demande de l'intéressé(e) et remis en main propre, pour servir et valoir ce que de droit en vue de l'établissement d'un acte notarié.
        """.trimIndent()
      }
      "suivi_medical" -> {
        val nbJours = jours.ifBlank { "..." }
        val enLettres = joursLettres.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        val debut = dateDebutFr.ifBlank { "{{date_debut}}" }
        """
          Je soussignée, Dr. LARBI. N, Médecin Spécialiste en Psychiatrie et Psychothérapie,
          Déclare que le/la patient(e) $nom $prenom, âgé(e) de $ageStr ans, suivi(e) dans le cadre de sa prise en charge médicale, nécessite un arrêt de travail de $nbJours jours$enLettres, à compter du $debut.

          Certificat établi pour servir et valoir ce que de droit.
        """.trimIndent()
      }
      "certificat_medical" -> {
        val tr1 = traitement1.ifBlank { "Sertraline 50 mg : 1 comprimé le matin" }
        val tr2Line = if (traitement2.isNotBlank()) "\n• $traitement2" else ""
        """
          Je soussignée, Dr. LARBI. N, Médecin Spécialiste en Psychiatrie et Psychothérapie,
          Certifie que Mr/Mme/Mlle $nom $prenom, né(e) le $naissanceStr, présente une affection psychique chronique et invalidante nécessitant un traitement par :
          • $tr1$tr2Line

          Le présent certificat est établi pour servir et valoir ce que de droit.
        """.trimIndent()
      }
      "justification" -> {
        val dConsult = dateConsultationFr.ifBlank { "{{date_consultation}}" }
        """
          Je soussignée, Dr. LARBI. N, Médecin Spécialiste en Psychiatrie et Psychothérapie,
          Certifie que Mr/Mme/Mlle $nom $prenom, né(e) le $naissanceStr, a été présent(e) à la date du $dConsult à ma consultation.

          Attestation établie à la demande de l'intéressé(e), pour servir et valoir ce que de droit.
        """.trimIndent()
      }
      "ordonnance" -> {
        if (ordonnanceLines.isNotEmpty()) {
          ordonnanceLines.mapIndexed { idx, line -> "${idx + 1}. $line" }.joinToString("\n\n")
        } else {
          "1. Sertraline 50 mg comprimé : 1 comprimé le matin pendant 30 jours.\n\n2. Alprazolam 0,25 mg comprimé : 1/2 comprimé le soir si besoin (max 14 jours)."
        }
      }
      else -> ""
    }
  }

  /**
   * Construit la feuille A5 complète fidèle à la maquette papier Dr. LARBI. N.
   */
  fun renderFullStationeryHtml(
    context: Context?,
    docType: String,
    patientLastName: String,
    patientFirstName: String,
    patientAge: Int?,
    displayedDateFr: String,
    bodyText: String,
  ): String {
    val title = ClinicalFormatters.documentTypeLabelFr(docType)
    val emblemSvg = resolveBrandSvg(context)
    val escapedBodyHtml = bodyTextToHtml(bodyText)
    val ageDisplay = patientAge?.let { "$it ans" } ?: "—"
    val lastEsc = escapeHtml(patientLastName.ifBlank { "—" })
    val firstEsc = escapeHtml(patientFirstName.ifBlank { "—" })
    val dateEsc = escapeHtml(displayedDateFr.ifBlank { "—" })

    return """
      <!doctype html>
      <html lang="fr">
      <head>
        <meta charset="utf-8" />
        <title>${escapeHtml(title)} — Dr. LARBI. N</title>
        <style>
          @page { size: A5 portrait; margin: 0; }
          * { box-sizing: border-box; }
          html, body {
            margin: 0; padding: 0;
            background: #eef6f3;
            font-family: "Georgia", "Times New Roman", serif;
            color: #10241E;
            -webkit-print-color-adjust: exact;
            print-color-adjust: exact;
          }
          .doc-sheet {
            position: relative;
            width: 100%;
            max-width: 148mm;
            min-height: 204mm;
            margin: 8px auto;
            padding: 13mm 12mm 11mm;
            background: #ffffff;
            box-shadow: 0 8px 28px rgba(22, 94, 75, 0.10);
            border-radius: 6px;
            display: flex;
            flex-direction: column;
            overflow: hidden;
          }
          .doc-watermark {
            position: absolute;
            top: 52%;
            left: 50%;
            transform: translate(-50%, -48%);
            width: 82%;
            max-width: 105mm;
            pointer-events: none;
            z-index: 0;
          }
          .doc-entete {
            position: relative;
            z-index: 1;
            display: grid;
            grid-template-columns: 1.15fr 56px 0.85fr;
            gap: 8px;
            align-items: start;
            color: #165E4B;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
          }
          .doc-entete__left {
            text-align: center;
            font-size: 9.5px;
            line-height: 1.38;
          }
          .doc-entete__nom {
            font-weight: 800;
            font-size: 11px;
            margin: 0 0 2px;
          }
          .doc-entete__spec {
            font-weight: 600;
            margin: 0;
          }
          .doc-entete__rule {
            border: none;
            border-top: 1.4px solid #165E4B;
            margin: 4px 2px;
          }
          .doc-entete__ar {
            direction: rtl;
            font-size: 10px;
            font-weight: 700;
            line-height: 1.45;
          }
          .doc-entete__ordre {
            font-weight: 700;
            font-size: 9px;
            margin: 2px 0 0;
          }
          .doc-entete__logo {
            display: flex;
            align-items: center;
            justify-content: center;
            padding-top: 26px;
          }
          .doc-entete__right {
            padding-top: 4px;
            padding-left: 8px;
            font-size: 10px;
            font-weight: 700;
            line-height: 1.75;
            color: #165E4B;
          }
          .doc-entete__right p { margin: 0; }
          .doc-entete__right span.val { font-weight: 600; color: #0F241D; }
          .doc-titre {
            position: relative;
            z-index: 1;
            margin: 18px 0 14px;
            text-align: center;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
            font-size: 16px;
            font-weight: 800;
            color: #165E4B;
            text-decoration: underline;
            text-decoration-thickness: 1.5px;
            text-underline-offset: 4px;
          }
          .doc-corps {
            position: relative;
            z-index: 1;
            flex: 1;
            font-size: 11.5px;
            line-height: 1.68;
            color: #12211C;
            padding: 4px 4px 18px;
          }
          .doc-corps p {
            margin: 0 0 10px;
            text-align: justify;
          }
          .doc-corps ul {
            margin: 4px 0 12px;
            padding-left: 22px;
          }
          .doc-corps li {
            margin-bottom: 4px;
            font-weight: 600;
          }
          .doc-footer {
            position: relative;
            z-index: 1;
            margin-top: auto;
            border-top: 1.4px solid #165E4B;
            padding-top: 6px;
            display: flex;
            justify-content: space-between;
            align-items: center;
            gap: 8px;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
            color: #165E4B;
            font-size: 8.2px;
            font-weight: 700;
          }
          .doc-footer__addr {
            text-align: center;
            flex: 1;
            line-height: 1.38;
          }
          .doc-footer__social {
            display: flex;
            flex-direction: column;
            gap: 3px;
            font-size: 8px;
            white-space: nowrap;
          }
          .doc-footer__social-row {
            display: flex;
            align-items: center;
            gap: 4px;
          }
          @media print {
            html, body { background: #ffffff !important; }
            .doc-sheet {
              margin: 0 !important;
              box-shadow: none !important;
              border-radius: 0 !important;
              min-height: 198mm;
            }
          }
        </style>
      </head>
      <body>
        <article class="doc-sheet">
          <div class="doc-watermark" aria-hidden="true">$HANDS_BRAIN_WATERMARK_SVG</div>
          <header class="doc-entete">
            <div class="doc-entete__left">
              <p class="doc-entete__nom">Dr. LARBI. N</p>
              <p class="doc-entete__spec">Médecin Spécialiste en Psychiatrie<br/>et Psychothérapie</p>
              <hr class="doc-entete__rule"/>
              <div class="doc-entete__ar" lang="ar" dir="rtl">
                <div>الدكتورة العربي - ن -</div>
                <div>طبيبة مختصة في الأمراض النفسية</div>
                <div>العقلية والعصبية</div>
              </div>
              <hr class="doc-entete__rule"/>
              <p class="doc-entete__ordre">N° d'Ordre: 16 / 16780<br/>Tel: 0554813911</p>
            </div>
            <div class="doc-entete__logo">$emblemSvg</div>
            <div class="doc-entete__right">
              <p>Date: <span class="val">$dateEsc</span></p>
              <p>Nom: <span class="val">$lastEsc</span></p>
              <p>Prénom : <span class="val">$firstEsc</span></p>
              <p>Age : <span class="val">$ageDisplay</span></p>
            </div>
          </header>

          <h1 class="doc-titre">${escapeHtml(title)}</h1>

          <section class="doc-corps">$escapedBodyHtml</section>

          <footer class="doc-footer">
            <div class="doc-footer__addr">
              <div>Rue frères Merzoug N° 36 Mahelma Zeralda</div>
              <div>( en face la FAC de Sidi Abdellah à coté de la pompe à Essence Belle Vue )</div>
            </div>
            <div class="doc-footer__social">
              <div class="doc-footer__social-row">
                <svg width="11" height="11" viewBox="0 0 24 24" fill="#1877F2"><circle cx="12" cy="12" r="11"/><path d="M15 8h-2c-.6 0-1 .4-1 1v2h3l-.4 3H12v7h-3v-7H7v-3h2V9c0-2.2 1.8-4 4-4h2v3z" fill="#fff"/></svg>
                <span>Dr Larbi Psychiatre</span>
              </div>
              <div class="doc-footer__social-row">
                <svg width="11" height="11" viewBox="0 0 24 24"><rect x="2" y="2" width="20" height="20" rx="6" fill="#E1306C"/><circle cx="12" cy="12" r="4.5" stroke="#fff" stroke-width="2" fill="none"/><circle cx="17.5" cy="6.5" r="1.2" fill="#fff"/></svg>
                <span>Dr Larbi Psychiatre</span>
              </div>
            </div>
          </footer>
        </article>
      </body>
      </html>
    """.trimIndent()
  }

  private fun bodyTextToHtml(text: String): String {
    val lines = text.trim().lines()
    val sb = StringBuilder()
    var inList = false
    val paragraphBuf = mutableListOf<String>()

    fun flushParagraph() {
      if (paragraphBuf.isNotEmpty()) {
        val joined = paragraphBuf.joinToString("<br/>") { escapeHtml(it) }
        sb.append("<p>").append(joined).append("</p>")
        paragraphBuf.clear()
      }
    }

    fun closeList() {
      if (inList) {
        sb.append("</ul>")
        inList = false
      }
    }

    for (raw in lines) {
      val t = raw.trim()
      when {
        t.isEmpty() -> {
          flushParagraph()
          closeList()
        }
        t.startsWith("•") || t.startsWith("- ") -> {
          flushParagraph()
          if (!inList) {
            sb.append("<ul>")
            inList = true
          }
          val item = t.removePrefix("•").removePrefix("-").trim()
          sb.append("<li>").append(escapeHtml(item)).append("</li>")
        }
        else -> {
          closeList()
          paragraphBuf.add(t)
        }
      }
    }
    flushParagraph()
    closeList()
    return sb.toString()
  }

  private fun escapeHtml(raw: String): String {
    return raw
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
  }

  fun wrapPrintableHtml(rawHtml: String, title: String = "Document MindCare"): String {
    val trimmed = rawHtml.trim()
    if (trimmed.startsWith("<!doctype", ignoreCase = true) || trimmed.startsWith("<html", ignoreCase = true)) {
      return trimmed
    }
    return """
      <!doctype html>
      <html lang="fr">
      <head>
        <meta charset="utf-8" />
        <title>${escapeHtml(title)}</title>
        <style>
          @page { size: A5 portrait; margin: 0; }
          * { box-sizing: border-box; }
          body { font-family: "Georgia", serif; color: #10241E; padding: 14px; line-height: 1.55; background: #fff; }
          .doc-entete { display: grid; grid-template-columns: 1.1fr 48px 0.9fr; gap: 8px; color: #165E4B; font-family: sans-serif; font-size: 10px; }
          .doc-entete__identite { text-align: center; }
          .doc-entete__filet { border: none; border-top: 1.4px solid #165E4B; margin: 4px 0; }
          .doc-entete__ar { direction: rtl; font-weight: 700; }
          .doc-titre { text-align: center; color: #165E4B; text-decoration: underline; margin: 16px 0 12px; font-size: 16px; }
          .doc-corps p { text-align: justify; margin: 0 0 10px; }
          .doc-liste { padding-left: 20px; }
        </style>
      </head>
      <body>$trimmed</body>
      </html>
    """.trimIndent()
  }

  fun printWebView(
    context: Context,
    webView: WebView,
    docNumber: String,
    onPrinted: () -> Unit = {},
  ): Boolean {
    val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (pm == null) {
      Toast.makeText(context, "Service d'impression indisponible sur cet appareil.", Toast.LENGTH_SHORT).show()
      return false
    }
    val jobName = "MindCare_${docNumber.ifBlank { "Document" }}"
    val adapter = webView.createPrintDocumentAdapter(jobName)
    pm.print(jobName, adapter, PrintAttributes.Builder().build())
    onPrinted()
    return true
  }

  fun printHtmlDirectly(
    context: Context,
    docNumber: String,
    rawHtml: String,
    onPrinted: () -> Unit = {},
  ) {
    val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (pm == null) {
      Toast.makeText(context, "Service d'impression indisponible.", Toast.LENGTH_SHORT).show()
      return
    }
    val html = wrapPrintableHtml(rawHtml, title = docNumber)
    val webView = WebView(context).apply {
      settings.allowFileAccess = false
      settings.allowContentAccess = false
    }
    var dispatched = false
    webView.webViewClient = object : WebViewClient() {
      override fun onPageFinished(view: WebView?, url: String?) {
        if (dispatched) return
        dispatched = true
        printWebView(context, view ?: webView, docNumber, onPrinted)
      }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
  }
}
