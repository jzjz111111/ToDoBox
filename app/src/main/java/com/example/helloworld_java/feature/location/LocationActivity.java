package com.example.helloworld_java.feature.location;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import com.example.helloworld_java.ui.theme.ThemeManager;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import com.baidu.location.BDLocation;
import com.baidu.location.BDLocationListener;
import com.baidu.location.LocationClient;
import com.baidu.location.LocationClientOption;
import com.baidu.mapapi.map.BaiduMap;
import com.baidu.mapapi.map.MapStatusUpdate;
import com.baidu.mapapi.map.MapStatusUpdateFactory;
import com.baidu.mapapi.map.MapView;
import com.baidu.mapapi.map.MyLocationData;
import com.baidu.mapapi.model.LatLng;
import com.example.helloworld_java.R;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

public class LocationActivity extends AppCompatActivity {
    public LocationClient mLocationClient;
    private TextView positionText;
    private MapView mapView;
    private BaiduMap baiduMap;
    private boolean isFirstLocate =true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 主题必须在 setContentView 之前应用：布局里的 ?attr/colorPrimary 是这时解析的
        ThemeManager.applyTheme(this);
        // 必须在 setContentView 之前：布局里的 MapView 创建时就会用到地图 SDK
        BaiduMapInitializer.ensureInitialized(this);
        setContentView(R.layout.activity_location);
        positionText = findViewById(R.id.tv_location);
        mapView=findViewById(R.id.mapView);
        baiduMap=mapView.getMap();
        baiduMap.setMyLocationEnabled(true);
        applyPermissions();
    }
    private void applyPermissions() {
        List<String> permissionList = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionList.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        // 只有 Android 13+ 才申请通知权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionList.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (!permissionList.isEmpty()) {
            String[] permissions = permissionList.toArray(new String[0]);
            ActivityCompat.requestPermissions(this, permissions, 1);
        } else {
            initLocation();
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1) {
            if (grantResults.length > 0) {
                for (int result : grantResults) {
                    if (result != PackageManager.PERMISSION_GRANTED) {
                        Toast.makeText(this, R.string.permission_all_required, Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                }
                initLocation(); // 权限同意 → 初始化定位
            } else {
                Toast.makeText(this, R.string.unknown_error, Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
    private void initLocation() {
        try {
            LocationClient.setAgreePrivacy(true);
            mLocationClient = new LocationClient(getApplicationContext());
            mLocationClient.registerLocationListener(new MyLocationListener());
            LocationClientOption option = new LocationClientOption();
            option.setCoorType("bd09ll");
            option.setScanSpan(1000);
            option.setOpenGps(true);
            option.setIsNeedAddress(true);
            option.setLocationMode(LocationClientOption.LocationMode.Hight_Accuracy);
            mLocationClient.setLocOption(option);
            requestLocation(); // 启动定位
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this,
                    getString(R.string.location_init_failed, String.valueOf(e.getMessage())),
                    Toast.LENGTH_SHORT).show();
        }
    }
    private void requestLocation() {
        if (mLocationClient != null && !mLocationClient.isStarted()) {
            mLocationClient.start();
        }
    }
    // 定位监听
    public class MyLocationListener implements BDLocationListener {
        @Override
        public void onReceiveLocation(BDLocation location) {
            if (location == null || positionText == null) return;
            StringBuilder currentLocation = new StringBuilder();
            currentLocation.append(getString(R.string.label_latitude)).append(location.getLatitude()).append("\n");
            currentLocation.append(getString(R.string.label_longitude)).append(location.getLongitude()).append("\n");
            currentLocation.append(getString(R.string.label_country)).append(location.getCountry()).append("\n");
            currentLocation.append(getString(R.string.label_province)).append(location.getProvince()).append("\n");
            currentLocation.append(getString(R.string.label_city)).append(location.getCity()).append("\n");
            currentLocation.append(getString(R.string.label_district)).append(location.getDistrict()).append("\n");
            currentLocation.append(getString(R.string.label_street)).append(location.getStreet()).append("\n");
            if (location.getLocType() == BDLocation.TypeGpsLocation||location.getLocType() == BDLocation.TypeNetWorkLocation) {
               navigateTo(location);
            }
            positionText.setText(currentLocation);
        }
    }
    private void navigateTo(BDLocation location){
        if(isFirstLocate){
            LatLng ll=new LatLng(location.getLatitude(),location.getLongitude());
            MapStatusUpdate update= MapStatusUpdateFactory.newLatLng(ll);
            baiduMap.animateMapStatus(update);
            update=MapStatusUpdateFactory.zoomTo(16f);
            baiduMap.animateMapStatus(update);
            isFirstLocate=false;
        }
        MyLocationData.Builder locationBuilder=new MyLocationData.Builder();
        locationBuilder.latitude(location.getLatitude());
        locationBuilder.longitude(location.getLongitude());
        MyLocationData locationData=locationBuilder.build();
        baiduMap.setMyLocationData(locationData);
    }

    @Override
    protected  void onResume(){
        super.onResume();
        mapView.onResume();
    }
    @Override
    protected void onPause(){
        super.onPause();
        mapView.onPause();
    }
    // 页面销毁时停止定位
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mLocationClient != null) {
            mLocationClient.stop();
        }
        mapView.onDestroy();
        baiduMap.setMyLocationEnabled(false);
    }
}