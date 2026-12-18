package com.aivishu.app.voice
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection
class GeminiClient {
 fun ask(key:String,model:String,prompt:String):String {
 require(model.matches(Regex("[A-Za-z0-9._-]+")))
 val c=URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpsURLConnection
 try {
 c.requestMethod="POST"; c.connectTimeout=15000; c.readTimeout=30000; c.doOutput=true
 c.setRequestProperty("Content-Type","application/json"); c.setRequestProperty("x-goog-api-key",key)
 val body=JSONObject().put("contents",JSONArray().put(JSONObject().put("parts",JSONArray().put(JSONObject().put("text",prompt)))))
 c.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}
 if(c.responseCode !in 200..299) error("AI request failed: "+c.responseCode)
 return JSONObject(c.inputStream.bufferedReader().use{it.readText()}).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
 } finally {c.disconnect()}
 }
}
