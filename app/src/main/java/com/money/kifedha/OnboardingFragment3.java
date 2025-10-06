package com.money.kifedha;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import android.widget.Toast;

public class OnboardingFragment3 extends Fragment {

    private static final int SMS_PERMISSION_CODE = 100;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_onboarding_3, container, false);

        Button btnAllowSms = view.findViewById(R.id.btn_allow_sms3);
        btnAllowSms.setOnClickListener(v -> requestSmsPermission());

        return view;
    }

    private void requestSmsPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(), new String[]{Manifest.permission.READ_SMS}, SMS_PERMISSION_CODE);
        } else {
            Toast.makeText(requireContext(), "SMS permission already granted!", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(requireContext(), "SMS permission granted!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "SMS permission denied.", Toast.LENGTH_SHORT).show();
            }
        }
    }
}