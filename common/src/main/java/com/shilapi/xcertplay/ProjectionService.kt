package com.shilapi.xcertplay

import android.app.*
import android.content.Intent
import android.os.*
import android.view.Surface
import com.shilapi.xcertplay.airplay.*
import com.shilapi.xcertplay.network.P2pResetTicket
import com.shilapi.xcertplay.network.WirelessStartupFailure
import com.shilapi.xcertplay.media.*
import com.shilapi.xcertplay.orchestration.*
import com.shilapi.xcertplay.transport.Iap2IdentificationConfig
import com.shilapi.xcertplay.transport.UsbDeviceId
import com.shilapi.xcertplay.host.R
import com.shilapi.xcertplay.AirPlayPersistence as P
import com.`val`.carlauncher.platform.ProjectionProtocol as Proto

/** Private, bound service. All session mutations including Surface retirement are serialized. */
class ProjectionService : Service() {
    private var pendingReset: P2pResetTicket? = null
    private var resetId = 0L
    private val thread = HandlerThread("ProjectionCore")
    private lateinit var queue: Handler
    private lateinit var inbox: Messenger
    private var client: Messenger? = null
    private var controller: CarPlayController? = null
    private var sink: AndroidMediaSink? = null
    private var output: Surface? = null
    private var liveSession: AirPlaySession? = null
    private var generation = 0
    private var state = Proto.STATE_IDLE
    private var mode = 0
    private val modes = listOf(WirelessHotspotMode.MANUAL, WirelessHotspotMode.EXISTING_WIFI, WirelessHotspotMode.WIFI_P2P)
    override fun onCreate() {
        super.onCreate()
        thread.start()
        queue = Handler(thread.looper) { msg ->
            try { dispatch(msg) } catch (e: Exception) {
                android.util.Log.e("VPProjection","Core failure: "+e.javaClass.simpleName)
                stopSession()
                publish(Proto.STATE_ERROR)
            }
            true
        }
        inbox = Messenger(queue)
    }
    override fun onBind(intent: Intent) = inbox.binder
    override fun onDestroy() {
        queue.post {
            client = null
            try { stopSession() } finally { replace(null) }
        }
        thread.quitSafely()
        super.onDestroy()
    }
    private fun publish(value: String, wifiResult: Int = 0) {
        state=value
        if (value != Proto.STATE_P2P_CONFIRM) pendingReset = null
        val reply = Message.obtain(null, Proto.MSG_STATE)
        reply.data=Bundle().apply {
            putString(Proto.KEY_STATE, state)
            if (pendingReset != null) putLong(Proto.KEY_RESET_ID, resetId)
            putInt(Proto.KEY_WIFI_RESULT, wifiResult)
            putString(Proto.KEY_TARGET,P.loadMfiTarget(this@ProjectionService).name)
            putString(Proto.KEY_PHONE,DiPlayPreferences.phoneAddress(this@ProjectionService)?.let { DiPlayPreferences.phoneName(this@ProjectionService) }.orEmpty())
            putInt(Proto.KEY_MODE,mode)
            putBoolean(Proto.KEY_CONNECTED,liveSession != null)
            putBoolean(Proto.KEY_RUNNING,controller!=null)
            putString(Proto.KEY_SSID,P.loadManualHotspotSsid(this@ProjectionService))
            putString(Proto.KEY_PASSWORD,P.loadManualHotspotPassphrase(this@ProjectionService))
        }
        try { client?.send(reply) } catch (_:RemoteException) { client=null }
    }
    private fun replace(next:Surface?) {
        output?.let { old -> sink?.clearSurface(110,old); old.release() }
        output=next
        if(next!=null && next.isValid) sink?.setSurface(110,next)
    }
    private fun dispatch(msg:Message) {
        val b=msg.data
        if(msg.what==Proto.MSG_REGISTER) {
            if (client != msg.replyTo && pendingReset != null) {
                pendingReset = null
                state = Proto.STATE_P2P_STOPPED
            }
            client=msg.replyTo
            mode=if(P.loadWirelessEnabled(this)) modes.indexOf(P.loadWirelessHotspotMode(this)).coerceAtLeast(0) else Proto.MODE_USB
            publish(state)
            return
        }
        if(client==null || msg.replyTo!=client) return
        when(msg.what) {
            Proto.MSG_SURFACE -> replace(b.getParcelable<Surface>(Proto.KEY_SURFACE))
            Proto.MSG_SAVE_WIFI -> {
                val request = msg.arg1
                val selected = b.getInt(Proto.KEY_MODE, -1)
                if (controller != null || selected != mode ||
                    mode !in listOf(Proto.MODE_MANUAL_HOTSPOT, Proto.MODE_EXISTING_WIFI))
                    return publish(state, -request)
                val name = b.getString(Proto.KEY_SSID).orEmpty()
                val pass = b.getString(Proto.KEY_PASSWORD).orEmpty()
                if (ManualHotspotValidation.error(name, pass) != null)
                    return publish(Proto.STATE_CREDENTIALS, -request)
                if (mode == Proto.MODE_EXISTING_WIFI) P.saveExistingWifiCredentials(this, name, pass)
                else P.saveManualCredentials(this, name, pass)
                publish(Proto.STATE_IDLE, request)
            }
            Proto.MSG_CONNECT -> if(controller==null) {
                mode=b.getInt(Proto.KEY_MODE).coerceIn(0,3).let{if(it==Proto.MODE_EXISTING_WIFI) Proto.MODE_WIFI_DIRECT else it}
                val consent = b.getLong(Proto.KEY_RESET_ID)
                val approved = pendingReset
                pendingReset = null
                val reset = if (consent == 0L) null else {
                    if (mode != Proto.MODE_WIFI_DIRECT || consent != resetId ||
                        approved == null || !approved.valid(SystemClock.elapsedRealtime()))
                        return publish(Proto.STATE_P2P_STOPPED)
                    approved
                }
                val wifi=mode!=Proto.MODE_USB
                val kind=modes.getOrElse(mode){P.loadWirelessHotspotMode(this)}
                if(mode<Proto.MODE_WIFI_DIRECT) {
                    val existing = mode == Proto.MODE_EXISTING_WIFI
                    val ssid = if (existing) P.loadExistingWifiSsid(this) else P.loadManualHotspotSsid(this)
                    val pass = if (existing) P.loadExistingWifiPassphrase(this) else P.loadManualHotspotPassphrase(this)
                    if (ManualHotspotValidation.error(ssid, pass) != null) return publish(Proto.STATE_CREDENTIALS)
                }
                P.saveWirelessEnabled(this,wifi)
                if(wifi) P.saveWirelessHotspotMode(this,kind)
                val sdk=Build.VERSION.SDK_INT
                val required=if(wifi) WirelessPermissions.required(kind,sdk) else WiredPermissions.required(sdk)
                val missing=required.filter{checkSelfPermission(it)!=0}
                val ask=WirelessPermissions.toRequest(required,missing).toMutableList()
                if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=0 && !b.getBoolean(Proto.KEY_ASKED)) ask.add(android.Manifest.permission.RECORD_AUDIO)
                if(ask.isNotEmpty()){
                    if(b.getBoolean(Proto.KEY_ASKED)) return publish(Proto.STATE_PERMISSION)
                    val request=Message.obtain(null,Proto.MSG_REQUEST_PERMISSIONS)
                    request.data=Bundle().apply {putStringArray(Proto.KEY_PERMISSIONS,ask.toTypedArray())}
                    client?.send(request)
                    return
                }
                if(!wifi && android.net.VpnService.prepare(this)!=null) {
                    client?.send(Message.obtain(null,Proto.MSG_VPN))
                    return
                }
                if(output?.isValid!=true) return publish(Proto.STATE_SURFACE)
                publish(if (reset == null) Proto.STATE_STARTING else Proto.STATE_P2P_RESETTING)
                startSession(wifi,kind,b.getInt(Proto.KEY_WIDTH),b.getInt(Proto.KEY_HEIGHT),reset)
            }
            Proto.MSG_DISCONNECT -> { stopSession(); publish(Proto.STATE_IDLE) }
            Proto.MSG_TOUCH -> {
                val xy=b.getFloatArray(Proto.KEY_POINTS) ?: return
                controller?.sendTouch(xy.indices.step(4).map { i ->
                    AirPlayContact(xy[i].toInt(),xy[i+1].toDouble(),xy[i+2].toDouble(),xy[i+3]!=0f)
                })
            }
            Proto.MSG_AUTH -> if(controller==null) {
                val target=MfiTarget.valueOf(b.getString(Proto.KEY_TARGET) ?: return)
                val param=b.getString(Proto.KEY_PARAM).orEmpty().trim()
                if(target==MfiTarget.I2C) {
                    if(!param.startsWith("/dev/i2c-")) return publish(Proto.STATE_CONFIG)
                    P.saveMfiI2cPath(this,param)
                }
                if(target==MfiTarget.REMOTE){
                    if(!param.startsWith("https://")) return publish(Proto.STATE_CONFIG)
                    P.saveRemoteMfiServer(this,param)
                    P.saveRemoteMfiToken(this,b.getString(Proto.KEY_TOKEN).orEmpty())
                }
                P.saveMfiTarget(this,target)
                publish(Proto.STATE_IDLE)
            }
            Proto.MSG_PHONE -> if(controller==null) {
                val address=b.getString(Proto.KEY_ADDRESS).orEmpty()
                if(address.isEmpty()) getSharedPreferences("diplay",0).edit().remove("phone_address").remove("phone_name").apply()
                else DiPlayPreferences.savePhone(this,address,b.getString(Proto.KEY_PHONE).orEmpty())
                publish(Proto.STATE_IDLE)
            }
            Proto.MSG_MODE -> if (controller == null) {
                mode = b.getInt(Proto.KEY_MODE).coerceIn(Proto.MODE_MANUAL_HOTSPOT, Proto.MODE_USB).let{if(it==Proto.MODE_EXISTING_WIFI) Proto.MODE_WIFI_DIRECT else it}
                P.saveWirelessEnabled(this, mode != Proto.MODE_USB)
                modes.getOrNull(mode)?.let { P.saveWirelessHotspotMode(this, it) }
                publish(Proto.STATE_IDLE)
            }
        }
    }
    private fun stopSession() {
        generation++
        pendingReset = null
        liveSession=null
        CarPlayBackgroundSession.active=false
        val old=controller
        controller=null
        runCatching { CarPlayMediaKeys.detach(old) }
        runCatching { old?.close() }.onFailure {
            android.util.Log.w("VPProjection", "Receiver cleanup: " + it.javaClass.simpleName)
        }
        runCatching { sink?.close() }
        sink=null
        if(old!=null) CarPlayBackgroundSession.clear(old)
        stopForeground(STOP_FOREGROUND_REMOVE)
    }
    private fun foreground(mic:Boolean){
        val channel="vp_projection"
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(channel,"CarPlay",NotificationManager.IMPORTANCE_LOW))
        val launch=packageManager.getLaunchIntentForPackage(packageName)?.putExtra(Proto.EXTRA_TAB,Proto.TAB_CARPLAY)
        val notice=Notification.Builder(this,channel).setSmallIcon(R.drawable.ic_diplay_notification)
            .setContentTitle("ValPyenCarLauncher").setContentText("CarPlay").setOngoing(true)
        if(launch!=null) notice.setContentIntent(PendingIntent.getActivity(this,33,launch,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        if(Build.VERSION.SDK_INT>=29) startForeground(34,notice.build(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE or (if(mic && Build.VERSION.SDK_INT>=30) android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0))
        else startForeground(34,notice.build())
    }
    private fun failureState(error: CarPlayStatus.Failed, retried: Boolean): String {
        if (error.wifiResetRequired) {
            val ticket = error.resetTicket
            if (!retried && mode == Proto.MODE_WIFI_DIRECT && ticket != null &&
                ticket.valid(SystemClock.elapsedRealtime())) {
                pendingReset = ticket
                resetId++
                return Proto.STATE_P2P_CONFIRM
            }
            return Proto.STATE_P2P_STOPPED
        }
        return when (error.knownCause) {
            ConnectionFailureCause.WIFI_DIRECT_UNSUPPORTED -> Proto.STATE_P2P_UNAVAILABLE
            ConnectionFailureCause.WIFI_DIRECT_CHANNEL_UNAVAILABLE -> Proto.STATE_P2P_CHANNEL
            ConnectionFailureCause.NO_PAIRED_IPHONE, ConnectionFailureCause.CHOSEN_IPHONE_NOT_PAIRED,
            ConnectionFailureCause.IPHONE_NOT_CHOSEN -> Proto.STATE_PAIR_REQUIRED
            else -> when (error.startupFailure) {
                WirelessStartupFailure.WIFI_DIRECT_BESIDE_HOTSPOT -> Proto.STATE_P2P_BUSY
                WirelessStartupFailure.FIRST_TCP_TIMEOUT -> Proto.STATE_PHONE_TIMEOUT
                WirelessStartupFailure.BLUETOOTH_UNUSABLE -> Proto.STATE_BLUETOOTH
                else -> Proto.STATE_FAILED
            }
        }
    }

    private fun startSession(wifi:Boolean,kind:WirelessHotspotMode,w:Int,h:Int,reset:P2pResetTicket?) {
        val target=P.loadMfiTarget(this)
        val mic=checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==0
        if(runCatching { DiPlayBootstrap.ensure(this,target) }.isFailure) return publish(Proto.STATE_AUTH)
        val identity=P.loadIdentity(this)
        val id=DiPlayBootstrap.deviceId(identity)
        val model=P.loadModel(this).ifBlank{"CarPlay"}
        val maker=P.loadManufacturer(this).ifBlank{"ValPyen"}
        val config=try { CarPlayRuntimeConfig(
            mfiTarget=target, ch341Devices=if(target==MfiTarget.USB_CH341) listOf(UsbDeviceId(0x1a86,0x5512)) else emptyList(),
            linuxI2cPath=if(target==MfiTarget.I2C) P.loadMfiI2cPath(this) else null,
            remoteMfiServer=P.loadRemoteMfiServer(this).trim().ifEmpty{null},remoteMfiToken=P.loadRemoteMfiToken(this).ifEmpty{null},
            identification=Iap2IdentificationConfig(name="DiPlay",modelIdentifier=model,manufacturer=maker,serialNumber="DIPLAY-"+id.replace(":",""),firmwareVersion="0.1.0",hardwareVersion="1.0",carPlayUsbInterfaceNumber=3,locationInformationEnabled=false),
            label="DiPlay",hostName="diplay-"+id.replace(":","").lowercase(),hostMac=id.split(":").map{it.toInt(16).toByte()}.toByteArray(),
            transport=if(wifi) CarPlayTransport.WIRELESS else CarPlayTransport.WIRED,
            wirelessBluetoothDeviceAddress=DiPlayPreferences.phoneAddress(this),wirelessHotspotMode=kind,
            wifiP2pPreferredChannel=P.loadWifiP2pPreferredChannel(this),offerAllWirelessAddresses=P.loadWirelessOfferAllAddresses(this),
            manualHotspotSsid=P.loadManualHotspotSsid(this),manualHotspotPassphrase=P.loadManualHotspotPassphrase(this),
            manualHotspotSecurity=P.loadManualHotspotSecurity(this),manualHotspotBand=P.loadManualHotspotBand(this),
            manualHotspotChannel=P.loadManualHotspotChannel(this),manualHotspotInterface=P.loadManualHotspotInterface(this),
            existingWifiSsid=P.loadExistingWifiSsid(this),existingWifiPassphrase=P.loadExistingWifiPassphrase(this),
            existingWifiInterface=P.loadExistingWifiInterface(this).trim().ifEmpty{null},
            availableCurrentMilliAmps=P.loadUsbChargingCurrent(this).milliAmps)
        } catch (_:IllegalArgumentException){return publish(Proto.STATE_CONFIG)}
        val fps=P.loadFps(this)
        val video=AirPlayConfig(deviceName="DiPlay",deviceId=id,btMac=DiPlayBluetooth.localAddress(this)?:id,
            sourceVersion="950.7.1",main=AirPlayDisplayConfig(w,h,fps=fps),microphone=mic,hevc=P.loadHevcEnabled(this),
            manufacturer=maker,model=model,oemLabel="ValPyen").forTransport(wifi)
        foreground(mic)
        val token=++generation
        fun event(value:String) { queue.post {
            if(token==generation) {
                if(value==Proto.STATE_VIDEO && liveSession==null) return@post
                publish(value)
            }
        } }
        val renderer=AndroidMediaSink(surface=output,videoWidth=w,videoHeight=h,context=this,
            preferSoftwareHevcDecoder=P.loadHevcSoftwareDecoderEnabled(this),
            advancedAudioChannelMapping=P.loadAdvancedAudioChannelMapping(this),audioFocusEnabled=P.loadAudioFocusEnabled(this),
            audioFocusAutoYield=P.loadAudioFocusAutoYield(this),mediaChannel=P.loadMediaAudioChannel(this),
            navigationChannel=P.loadNavigationAudioChannel(this),navigationAttenuationDb=P.loadNavigationAudioAttenuationDb(this),
            callAttenuationDb=P.loadCallAudioAttenuationDb(this),mediaBufferMillis=P.loadMediaBufferMillis(this,wireless=wifi),
            callBufferMillis=MediaAudioBuffer.callMillis(wireless=wifi),onMediaAudioChanged=CarPlayMediaKeys::onMediaAudioChanged,
            callEchoCancellation=P.loadCallEchoCancellation(this),callVoiceFilter=P.loadCallVoiceFilter(this),
            callSpeakerphone={P.loadCallSpeakerphone(this)},callMediaOutput={P.loadCallMediaOutput(this)},
            mainVideoFrameRate=fps,onScreenFirstFrame={type,_ -> if(type==110) event(Proto.STATE_VIDEO)})
        sink=renderer
        val next=CarPlayController(this,config,video,identity,P.loadPairings(this){key,data->P.savePairing(this,key,data)},
            object:AirPlaySessionListener {
                override fun onSessionActive(session:AirPlaySession) {
                    queue.post {
                        if (token != generation) return@post
                        liveSession = session
                        CarPlayBackgroundSession.active = true
                        publish(if (session.hasRenderedMainFrame) Proto.STATE_VIDEO else state)
                    }
                }
                override fun onSessionEnded(session:AirPlaySession) {
                    queue.post {
                        if (token != generation || liveSession !== session) return@post
                        liveSession = null
                        CarPlayBackgroundSession.active = false
                        publish(Proto.STATE_WAITING)
                    }
                }
                override fun onHostUiRequested(session:AirPlaySession){queue.post{if(token==generation) runCatching { client?.send(Message.obtain(null,Proto.MSG_HOME)) }}}
            },CarPlayMediaEngine(renderer,mic),{ status ->
                when(status){
                    is CarPlayStatus.Failed -> {
                        queue.post {
                            if (token != generation) return@post
                            android.util.Log.w("VPProjection", "Receiver failed: cause=${status.knownCause} startup=${status.startupFailure} reset=${status.wifiResetRequired}")
                            stopSession()
                            publish(failureState(status, reset != null))
                        }
                        Unit
                    }
                    is CarPlayStatus.HotspotReady -> event(Proto.STATE_WAITING)
                    CarPlayStatus.WaitingForMfi -> event(Proto.STATE_MFI)
                    CarPlayStatus.WaitingForPairedIphone,CarPlayStatus.WaitingForIphone -> event(Proto.STATE_WAITING)
                    CarPlayStatus.Pairing -> event(Proto.STATE_PAIRING)
                    else -> Unit
                }
            },{P.loadLockdownRecord(this,it)},{P.loadNewestLockdownRecord(this)},{P.saveLockdownRecord(this,it)},{P.clearLockdownRecord(this,it)}, approvedReset = reset)
        controller=next
        CarPlayMediaKeys.attach(this,next)
        // Publish for the in-process consumers (media/call keys, wheel keys,
        // vehicle mute) that used to read the session from the host Activity.
        CarPlayBackgroundSession.store(next,renderer,w,h,this,
            CarPlaySessionDisplay(w,h,0,false,false,w,h)) { completion ->
            queue.post {
                try {
                    if (token == generation) { stopSession(); publish(Proto.STATE_IDLE) }
                } finally { completion() }
            }
        }
        publish(if (reset == null) Proto.STATE_WAITING else Proto.STATE_P2P_RESETTING)
        next.start()
    }
}
