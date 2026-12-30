package com.jarvis.assistant
import android.content.Context
import java.util.UUID
object LicenseStore {
 private const val PREFS="jarvis_license"; private const val DEVICE="device_id"; private const val TOKEN="token"; private const val PLAN="plan"
 private fun prefs(c:Context)=c.applicationContext.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
 fun deviceId(c:Context):String=prefs(c).getString(DEVICE,null)?:UUID.randomUUID().toString().also{prefs(c).edit().putString(DEVICE,it).apply()}
 fun token(c:Context)=prefs(c).getString(TOKEN,"").orEmpty()
 fun plan(c:Context)=prefs(c).getString(PLAN,"").orEmpty()
 fun isActivated(c:Context)=token(c).isNotBlank()
 fun save(c:Context,token:String,plan:String){prefs(c).edit().putString(TOKEN,token).putString(PLAN,plan).apply()}
}