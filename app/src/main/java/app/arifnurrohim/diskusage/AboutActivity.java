package app.arifnurrohim.diskusage;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

public class AboutActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        applyWindowInsets();
        findViewById(R.id.top_back).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.top_title)).setText(R.string.about);

        TextView version = findViewById(R.id.about_version);
        version.setText(getString(R.string.about_version, versionName()));

        View license = findViewById(R.id.about_license_row);
        license.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.about_license)
                .setMessage(R.string.about_license_body)
                .setPositiveButton(R.string.close, null)
                .show());
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.0.0";
        }
    }
}
