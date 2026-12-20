package app.arifnurrohim.diskusage;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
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

        String currentVersion = versionName();
        TextView version = findViewById(R.id.about_version);
        version.setText(getString(R.string.about_version, currentVersion));
        ((TextView) findViewById(R.id.about_footer))
                .setText(getString(R.string.version_footer, currentVersion));

        findViewById(R.id.about_website_row).setOnClickListener(v ->
                openUrl(R.string.about_website_url));
        findViewById(R.id.about_github_row).setOnClickListener(v ->
                openUrl(R.string.about_github_url));

        View license = findViewById(R.id.about_license_row);
        license.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.about_license)
                .setMessage(R.string.about_license_body)
                .setPositiveButton(R.string.close, null)
                .show());
    }

    private void openUrl(int urlRes) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(getString(urlRes))));
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.0.0";
        }
    }
}
