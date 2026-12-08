package com.example.notebookia._3_Yapay_Zeka_Sistemi
import com.example.notebookia._2_Cizim_Ve_PDF_Motoru.*
internal enum class AiProviderType(
    val displayName: String,
    val shortName: String,
    val subtitle: String,
    val keyHelpUrl: String,
    val defaultBaseUrl: String,
    val recommendedModels: List<String>,
    val supportsVisionByDefault: Boolean,
) {
    GEMINI(
        displayName = "Google Gemini",
        shortName = "Gemini",
        subtitle = "Hızlı metin, PDF ve el yazısı analizi (Ücretsiz katman mevcut)",
        keyHelpUrl = "https://aistudio.google.com/app/apikey",
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        recommendedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        supportsVisionByDefault = true,
    ),
    OPENAI(
        displayName = "OpenAI (ChatGPT)",
        shortName = "ChatGPT",
        subtitle = "GPT-4o serisi ile güçlü metin ve görsel anlama",
        keyHelpUrl = "https://platform.openai.com/api-keys",
        defaultBaseUrl = "https://api.openai.com/v1",
        recommendedModels = listOf("gpt-4o-mini", "gpt-4o", "o4-mini"),
        supportsVisionByDefault = true,
    ),
    CLAUDE(
        displayName = "Anthropic Claude",
        shortName = "Claude",
        subtitle = "Uzun belgelerde yüksek doğruluklu özet ve yazım",
        keyHelpUrl = "https://console.anthropic.com/settings/keys",
        defaultBaseUrl = "https://api.anthropic.com",
        recommendedModels = listOf("claude-sonnet-4-20250514", "claude-3-5-haiku-20241022"),
        supportsVisionByDefault = true,
    ),
    OPENAI_COMPATIBLE(
        displayName = "Özel Sağlayıcı (OpenAI Uyumlu)",
        shortName = "Özel AI",
        subtitle = "OpenRouter, Groq, Mistral veya HTTPS uyumlu kendi sunucunuz",
        keyHelpUrl = "https://openrouter.ai/keys",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        recommendedModels = listOf(
            "openai/gpt-4o-mini",
            "google/gemini-2.5-flash",
            "llama-3.3-70b-versatile",
            "mistral-small-latest",
        ),
        supportsVisionByDefault = true,
    ),
}
internal data class AiEndpointPreset(
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
)
internal val compatibleEndpointPresets = listOf(
    AiEndpointPreset("OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini"),
    AiEndpointPreset("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
    AiEndpointPreset("Mistral", "https://api.mistral.ai/v1", "mistral-small-latest"),
    AiEndpointPreset("Together", "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
)
internal data class AiProviderConfig(
    val provider: AiProviderType = AiProviderType.GEMINI,
    val apiKey: String = "",
    val modelId: String = AiProviderType.GEMINI.recommendedModels.first(),
    val customBaseUrl: String = AiProviderType.OPENAI_COMPATIBLE.defaultBaseUrl,
    val customSupportsVision: Boolean = true,
    val lastVerifiedAtMillis: Long? = null,
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && modelId.isNotBlank()
    val effectiveBaseUrl: String
        get() = when (provider) {
            AiProviderType.OPENAI_COMPATIBLE -> customBaseUrl.trim().trimEnd('/')
            else -> provider.defaultBaseUrl
        }
    val supportsVision: Boolean
        get() = when (provider) {
            AiProviderType.OPENAI_COMPATIBLE -> customSupportsVision
            else -> provider.supportsVisionByDefault
        }
}
internal data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val includedImage: Boolean = false,
    val isError: Boolean = false,
)
internal enum class AiActionType(
    val label: String,
    val shortDescription: String,
    val prefersVision: Boolean,
    val promptInstruction: String,
) {
    SUMMARIZE(
        label = "Özetle",
        shortDescription = "Sayfa veya belgeyi net maddelerle özetle",
        prefersVision = true,
        promptInstruction = "Bu içeriğin ana fikrini ve önemli noktalarını net, okunaklı Türkçe madde işaretleriyle özetle.",
    ),
    HANDWRITING_OCR(
        label = "El Yazısı → Metin",
        shortDescription = "Sayfadaki el yazısını veya PDF görselini temiz metne çevir",
        prefersVision = true,
        promptInstruction = "Verilen sayfa görüntüsündeki tüm el yazısını, notları ve metinleri eksiksiz ve temiz düz metne dönüştür. Sadece çıkarılan metni ver.",
    ),
    FIX_GRAMMAR(
        label = "Yazım Düzelt",
        shortDescription = "Yazım, noktalama ve imla hatalarını düzelt",
        prefersVision = false,
        promptInstruction = "Aşağıdaki metnin anlamını bozmadan Türkçe yazım, noktalama ve anlatım bozukluklarını düzelt. Sadece düzeltilmiş metni döndür.",
    ),
    REWRITE_PRO(
        label = "Profesyonel Yaz",
        shortDescription = "Daha resmî ve akıcı bir dille yeniden yaz",
        prefersVision = false,
        promptInstruction = "Bu metni daha profesyonel, akıcı ve kurumsal bir Türkçe ile yeniden yaz. Sadece yeni metni döndür.",
    ),
    SIMPLIFY(
        label = "Kısalt & Netleştir",
        shortDescription = "Gereksiz tekrarları atıp öz hale getir",
        prefersVision = false,
        promptInstruction = "Bu içeriği önemli bilgileri kaybetmeden daha kısa, öz ve kolay anlaşılır şekilde yeniden yaz.",
    ),
    EXPAND(
        label = "Genişlet",
        shortDescription = "Açıklama ve örneklerle detaylandır",
        prefersVision = false,
        promptInstruction = "Bu notları mantıklı alt başlıklar, açıklamalar ve örneklerle zenginleştirip genişlet.",
    ),
    STUDY_NOTES(
        label = "Çalışma Notu & Test",
        shortDescription = "Kavram özeti ve 5 soruluk mini test oluştur",
        prefersVision = true,
        promptInstruction = "Bu içerikten kısa bir çalışma özeti çıkar ve ardından cevap anahtarlı 5 adet çoktan seçmeli test sorusu hazırla.",
    ),
    ACTION_ITEMS(
        label = "Görev Listesi",
        shortDescription = "Yapılacaklar (☐) listesi oluştur",
        prefersVision = true,
        promptInstruction = "Bu içerikten çıkarılabilecek tüm görevleri ve eylem adımlarını her satırda '☐ ' olacak şekilde liste halinde yaz.",
    ),
    CREATE_TABLE(
        label = "Tablo Oluştur",
        shortDescription = "Bilgileri düzenli Markdown tablosuna çevir",
        prefersVision = true,
        promptInstruction = "Bu içerikteki bilgileri düzenli bir Markdown tablosu (| Başlık 1 | Başlık 2 | formatında) olarak sun. Sadece tabloyu üret.",
    ),
    DRAW_DIAGRAM(
        label = "Sayfaya Şema Çiz",
        shortDescription = "İstediğin diyagramı düzenlenebilir şekillere dönüştür",
        prefersVision = false,
        promptInstruction = "İsteğe uygun, okunaklı bir diyagramı SADECE şu JSON şemasıyla üret: {\"version\":1,\"elements\":[{\"type\":\"rectangle|ellipse|triangle|line|arrow|text\",\"x1\":0.0,\"y1\":0.0,\"x2\":1.0,\"y2\":1.0,\"text\":\"kısa etiket\",\"color\":\"#155EEF\",\"strokeWidth\":3}]}. Koordinatlar 0 ile 1 arasında normalize sayfa konumudur. En fazla 24 öğe kullan. Metin öğesinde x1,y1 sol üst, x2,y2 sağ alt; diğer şekillerde x1,y1 ve x2,y2 karşı köşelerdir. Markdown çiti veya JSON dışı açıklama ekleme.",
    ),
    TRANSLATE_TR(
        label = "Türkçeye Çevir",
        shortDescription = "Metni veya PDF sayfasını Türkçeye çevir",
        prefersVision = true,
        promptInstruction = "Verilen içeriği doğal ve akıcı Türkçeye çevir.",
    ),
    TRANSLATE_EN(
        label = "İngilizceye Çevir",
        shortDescription = "Metni doğal İngilizceye çevir",
        prefersVision = false,
        promptInstruction = "Verilen metni doğal ve profesyonel İngilizceye çevir. Sadece çeviriyi döndür.",
    ),
    SUGGEST_TITLE(
        label = "Başlık Öner",
        shortDescription = "Belge için kısa ve çarpıcı başlık üret",
        prefersVision = true,
        promptInstruction = "Bu belge veya sayfa içeriği için 2-5 kelimelik tek bir kısa, açıklayıcı başlık öner. Sadece başlığı yaz.",
    ),
}
