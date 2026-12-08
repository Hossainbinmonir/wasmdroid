package com.example.shizuku

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast

class WorkProfileAdminReceiver : DeviceAdminReceiver() {

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
        val admin = ComponentName(context, WorkProfileAdminReceiver::class.java)
        runCatching {
            dpm.setProfileName(admin, "Wasmdroid Work")
            dpm.setProfileEnabled(admin)
        }
        Toast.makeText(context, "Original Work Profile enabled", Toast.LENGTH_SHORT).show()
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(context, "Work Profile Admin active", Toast.LENGTH_SHORT).show()
    }
}
