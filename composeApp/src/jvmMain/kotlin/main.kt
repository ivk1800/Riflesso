import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import ru.ivk1800.riflesso.App
import ru.ivk1800.riflesso.Riflesso
import java.awt.Dimension

fun main() {
    Riflesso.initialize {
        isDebugLogsEnabled = true
    }
    application {
        Window(
            title = "Riflesso",
            state = rememberWindowState(width = 800.dp, height = 600.dp),
            onCloseRequest = ::exitApplication,
        ) {
            window.minimumSize = Dimension(350, 600)
            App()
        }
    }
}
