package com.dixlen.android

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File

data class AppUpdate(val versionCode:Int,val versionName:String,val apkUrl:String,val changelog:String,val mandatory:Boolean)

@Composable
fun UpdateBanner(api: Api) {
    val context=LocalContext.current; val scope=rememberCoroutineScope()
    var update by remember{mutableStateOf<AppUpdate?>(null)}
    var dismissed by remember{mutableStateOf(false)}
    var downloading by remember{mutableStateOf(false)}
    var progress by remember{mutableStateOf(0f)}
    var error by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(Unit){
        runCatching{
            val r=api.call("GET","/app/android/update?version_code=1&version_name=1.0.0",auth=false)
            val code=r.optInt("latest_version_code",1); val url=r.optString("apk_url")
            if(code>1 && url.startsWith("https://")) update=AppUpdate(code,r.optString("latest_version_name"),url,r.optString("changelog"),r.optBoolean("mandatory"))
        }
    }
    val u=update ?: return
    if(dismissed && !u.mandatory) return
    Box(Modifier.fillMaxSize().padding(horizontal=12.dp,vertical=10.dp),contentAlignment=Alignment.TopCenter){
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){DixlenMark(28.dp);Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text("Dixlen ${u.versionName} is available",fontWeight=FontWeight.Bold,fontSize=16.sp);Text("A new version is ready to install.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};if(!u.mandatory)Text("Later",color=Violet,fontWeight=FontWeight.Bold,modifier=Modifier.clickable{dismissed=true}.padding(8.dp))}
            if(u.changelog.isNotBlank()){Spacer(Modifier.height(10.dp));Text(u.changelog,fontSize=14.sp)}
            error?.let{Spacer(Modifier.height(8.dp));Text(it,color=MaterialTheme.colorScheme.error,fontSize=13.sp)}
            if(downloading){Spacer(Modifier.height(12.dp));LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth(),color=Violet)}
            Spacer(Modifier.height(12.dp))
            Button(onClick={
                if(Build.VERSION.SDK_INT>=26 && !context.packageManager.canRequestPackageInstalls()){
                    context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:${context.packageName}"))); return@Button
                }
                downloading=true;error=null
                scope.launch{
                    try{
                        val file=withContext(Dispatchers.IO){
                            val req=Request.Builder().url(u.apkUrl).build()
                            OkHttpClient().newCall(req).execute().use{res->
                                if(!res.isSuccessful) throw IllegalStateException("Download failed (${res.code})")
                                val body=res.body ?: throw IllegalStateException("Empty download")
                                val out=File(context.cacheDir,"dixlen-${u.versionName}.apk")
                                val total=body.contentLength(); var done=0L
                                body.byteStream().use{input->out.outputStream().use{output->val buf=ByteArray(64*1024);while(true){val n=input.read(buf);if(n<0)break;output.write(buf,0,n);done+=n;if(total>0)progress=done.toFloat()/total}}}
                                out
                            }
                        }
                        val uri=FileProvider.getUriForFile(context,"${context.packageName}.fileprovider",file)
                        context.startActivity(Intent(Intent.ACTION_VIEW).apply{setDataAndType(uri,"application/vnd.android.package-archive");addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)})
                    }catch(e:Exception){error=e.message}
                    downloading=false
                }
            },enabled=!downloading,modifier=Modifier.fillMaxWidth().height(50.dp),colors=ButtonDefaults.buttonColors(containerColor=Violet)){Text(if(downloading)"Downloading…" else "Download and install",fontWeight=FontWeight.Bold)}
        }
    }
}
