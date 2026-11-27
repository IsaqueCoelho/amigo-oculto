package com.cdi.amigooculto.core.designsystem.templates

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/** Os previews obrigatórios de uma tela inteira (DS §5.4): claro, escuro e `fontScale = 2f` em 320 dp. */
@Preview(name = "claro", showBackground = true, widthDp = 360, heightDp = 740)
@Preview(
    name = "escuro",
    showBackground = true,
    widthDp = 360,
    heightDp = 740,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "fonte 2x 320dp", showBackground = true, widthDp = 320, heightDp = 740, fontScale = 2f)
internal annotation class PreviewsDeTela
