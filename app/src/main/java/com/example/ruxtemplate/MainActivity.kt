package com.example.ruxtemplate

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.leitianpai.robotsdk.RobotService
import com.leitianpai.robotsdk.callback.SensorCallback
import com.leitianpai.robotsdk.commandlib.Light
import com.leitianpai.robotsdk.message.ActionMessage
import com.leitianpai.robotsdk.message.AntennaLightMessage
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private var mRobotService: RobotService? = null
    @Volatile
    private var motorReady: Boolean = false  // Flag que indica si el servo tiene alimentación
    // Mensajes para solicitar acciones al robot
    private val motorMessage = ActionMessage()
    private val antennaLightMessage = AntennaLightMessage()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        mRobotService = RobotService.getInstance(this)
        Thread {
            mRobotService?.robotOpenMotor()
            motorReady = true
        }.start()

        val helloButton = findViewById<Button>(R.id.buttonHello)
        helloButton.setOnClickListener {
            // IMPORTANTE: el TTS necesita conexión a Internet
            mRobotService?.robotPlayTTs("Hola") // TTS
            expressionChange("h0002") // Expresiones
            executeAction() // Movimientos
            //mRobotService?.robotControlSound("a0094") // Efectos de sonido
            lightAntenna()
        }

        setSensorCallbacks()
    }
    override fun onDestroy() {
        super.onDestroy()
        mRobotService?.let {
            it.robotCloseMotor()
            it.robotCloseSensor()
            it.robotCloseAntennaLight()
            it.unbindService()
        }
    }

    fun expressionChange(expression: String) {
        val handler = Handler(Looper.getMainLooper())

        mRobotService?.robotStartExpression(expression) // Mostrar una expresión

        handler.postDelayed({
            mRobotService?.robotChangeExpression("h0119") // Cambiar de expresión
        }, 5000) // Después de 5 segundos
        handler.postDelayed({
            mRobotService?.robotStopExpression() // Parar la expresión
        }, 10000) // Después de 10 segundos
    }

    fun executeAction() {
        val handler = Handler(Looper.getMainLooper())

        if (!motorReady) {
            handler.postDelayed({executeAction()}, 500) // Esperar a que el servo
            // tenga alimentación
            return
        }

        motorMessage.set(
            35, // number: Robot action number
            3, // speed: Robot execution speed.
            3 // stepNum: Robot step count.
        )
        mRobotService?.robotActionCommand(motorMessage)
    }

    fun setSensorCallbacks() {
        val callback: SensorCallback = object : SensorCallback {
            override fun onTapResponse() {
                println("tap") // Pulsación en la cabeza
                mRobotService?.robotControlSound("a0094") // Efectos de sonido
            }
            override fun onDoubleTapResponse() {
                println("double tap") // Doble pulsación en la cabeza
            }
            override fun onLongPressResponse() {
                println("long") // Pulsación larga en la cabeza
            }
            override fun onFallBackend() {
                println("back") // Detección de precipicio detrás
            }
            override fun onFallForward() {
                println("forward") // Detección de precipicio delante
            }
            override fun onFallRight() {
                println("right") // Detección de precipicio a la derecha
            }
            override fun onFallLeft() {
                println("left") // Detección de precipicio a la izquierda
            }
            override fun onTof() { // Detección de obstáculo
                println("object")
            }
        }
        // NOTA: debemos atrasar el encendido de los sensores unos milisegundos desde el onCreate
        // de la actividad para que el SDK esté preparado
        Thread {
            Thread.sleep(500)
            mRobotService?.robotOpenSensor()
            mRobotService?.robotRegisterSensorCallback(callback)
        }.start()
    }

    fun lightAntenna() {
        val handler = Handler(Looper.getMainLooper())

        antennaLightMessage.set(Light.PURPLE)
        mRobotService?.robotAntennaLight(antennaLightMessage)

        handler.postDelayed({
            mRobotService?.robotCloseAntennaLight()
        },10000)
    }
}

