package com.nfcai.shopping.ui.about;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.nfcai.shopping.BuildConfig;
import com.nfcai.shopping.R;

public class AboutFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_about, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Dynamic version from BuildConfig
        TextView versionText = view.findViewById(R.id.about_version_text);
        if (versionText != null) {
            versionText.setText(getString(R.string.about_version_format, BuildConfig.VERSION_NAME));
        }
    }
}
