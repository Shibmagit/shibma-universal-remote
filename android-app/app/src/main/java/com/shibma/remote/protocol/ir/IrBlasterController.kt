package com.shibma.remote.protocol.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import com.shibma.remote.core.model.RemoteAction

class IrBlasterController(context: Context) {
    private val irManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    private var rc5Toggle = 0

    val isAvailable: Boolean
        get() = irManager?.hasIrEmitter() == true

    fun sendAction(
        action: RemoteAction,
        codeSetId: String,
        customProntoCodes: Map<String, String>
    ): Result<String> {
        val customPronto = customProntoCodes[action.name]
        if (!customPronto.isNullOrBlank()) {
            return transmitPronto(customPronto).map { "Custom IR (${action.label})" }
        }
        val codeSet = IrBrandDatabase.findCodeSet(codeSetId)
            ?: return Result.failure(IllegalStateException("IR code set not found: $codeSetId"))
        val cmd = codeSet.commands[action]
            ?: return Result.failure(
                UnsupportedOperationException("${action.label} isn't defined in ${codeSet.label}. Add a custom Pronto code or switch to Wi-Fi/BT.")
            )
        val waveform = IrEncoders.encode(codeSet.protocol, codeSet.address, cmd, rc5Toggle)
        if (codeSet.protocol == IrProtocol.PHILIPS_RC5) {
            rc5Toggle = rc5Toggle xor 1
        }
        return transmitWaveform(waveform).map {
            "${codeSet.label} • 0x${cmd.toString(16).padStart(2, '0')}"
        }
    }

    fun transmitWaveform(waveform: IrWaveform): Result<Unit> {
        val manager = irManager
            ?: return Result.failure(IllegalStateException("No IR blaster hardware on this phone"))
        if (!manager.hasIrEmitter()) {
            return Result.failure(IllegalStateException("No IR blaster hardware detected"))
        }
        return runCatching {
            manager.transmit(waveform.carrierHz, waveform.patternUs)
        }
    }

    fun transmitPronto(rawPronto: String): Result<Unit> =
        IrEncoders.parseProntoHex(rawPronto).fold(
            onSuccess = { transmitWaveform(it) },
            onFailure = { Result.failure(it) }
        )
}
