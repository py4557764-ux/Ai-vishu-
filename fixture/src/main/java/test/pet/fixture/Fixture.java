package test.pet.fixture;
import android.app.*;
import android.os.Bundle;

/** Emits local synthetic messages in a fresh emulator. Never distributed as a user APK. */
public class Fixture extends Activity {
 public void onCreate(Bundle b) {
  super.onCreate(b);
  NotificationManager manager = getSystemService(NotificationManager.class);
  manager.createNotificationChannel(new NotificationChannel("test-pet","Synthetic pet test",NotificationManager.IMPORTANCE_DEFAULT));
  Notification note = new Notification.Builder(this,"test-pet").setSmallIcon(android.R.drawable.ic_dialog_info)
   .setCategory(Notification.CATEGORY_MESSAGE).setContentTitle("Synthetic event")
   .setContentText("Local test fixture only").build();
  manager.notify(17,note);
  finish();
 }
}
