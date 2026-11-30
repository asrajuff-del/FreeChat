package com.freechat.app;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattServer;
import android.bluetooth.BluetoothGattServerCallback;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.AdvertiseCallback;
import android.bluetooth.le.AdvertiseData;
import android.bluetooth.le.AdvertiseSettings;
import android.bluetooth.le.BluetoothLeAdvertiser;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.ParcelUuid;
import androidx.core.content.ContextCompat;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BleManager {

    public static final UUID SERVICE_UUID = UUID.fromString("0000b81d-0000-1000-8000-00805f9b34fb");
    public static final UUID MESSAGE_CHAR_UUID = UUID.fromString("7db3e235-3608-41f3-a03c-955fcbd2ea4b");

    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeScanner scanner;
    private BluetoothLeAdvertiser advertiser;
    private BluetoothGattServer gattServer;
    private BluetoothGatt bluetoothGatt;

    private List<BluetoothDevice> foundDevices = new ArrayList<>();
    private OnDeviceFoundListener listener;
    private OnMessageReceivedListener messageListener;
    private Context context;
    private String pendingMessage;

    public interface OnDeviceFoundListener {
        void onDeviceFound(String name, String address);
    }

    public interface OnMessageReceivedListener {
        void onMessageReceived(String senderAddress, String message);
    }

    public BleManager(Context context, OnDeviceFoundListener listener, OnMessageReceivedListener messageListener) {
        this.context = context;
        this.listener = listener;
        this.messageListener = messageListener;
        BluetoothManager manager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        if (manager != null) bluetoothAdapter = manager.getAdapter();
        if (bluetoothAdapter == null) bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    public boolean hasPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    public void startScan() {
        if (!hasPermissions() || bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) return;
        scanner = bluetoothAdapter.getBluetoothLeScanner();
        if (scanner != null) {
            try { scanner.startScan(scanCallback); } catch (Exception e) {}
        }
    }

    public void stopScan() {
        if (scanner != null) {
            try { scanner.stopScan(scanCallback); } catch (Exception e) {}
        }
    }

    private ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            BluetoothDevice device = result.getDevice();
            if (!foundDevices.contains(device)) {
                foundDevices.add(device);
                String name = "Unknown";
                try { name = device.getName(); if (name == null) name = "Unknown"; } catch (Exception e) {}
                if (listener != null) listener.onDeviceFound(name, device.getAddress());
            }
        }
    };

    public void startServer() {
        if (!hasPermissions() || bluetoothAdapter == null) return;
        BluetoothManager manager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        if (manager == null) return;

        gattServer = manager.openGattServer(context, serverCallback);
        if (gattServer == null) return;

        BluetoothGattService service = new BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY);
        BluetoothGattCharacteristic charac = new BluetoothGattCharacteristic(
                MESSAGE_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE | BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_WRITE | BluetoothGattCharacteristic.PERMISSION_READ
        );
        service.addCharacteristic(charac);
        gattServer.addService(service);

        advertiser = bluetoothAdapter.getBluetoothLeAdvertiser();
        if (advertiser != null) {
            AdvertiseSettings settings = new AdvertiseSettings.Builder()
                    .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                    .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                    .setConnectable(true)
                    .build();
            AdvertiseData data = new AdvertiseData.Builder()
                    .setIncludeDeviceName(true)
                    .addServiceUuid(new ParcelUuid(SERVICE_UUID))
                    .build();
            try { advertiser.startAdvertising(settings, data, advertiseCallback); } catch (Exception e) {}
        }
    }

    private AdvertiseCallback advertiseCallback = new AdvertiseCallback() {};

    private BluetoothGattServerCallback serverCallback = new BluetoothGattServerCallback() {
        @Override
        public void onCharacteristicWriteRequest(BluetoothDevice device, int requestId, BluetoothGattCharacteristic characteristic, boolean preparedWrite, boolean responseNeeded, int offset, byte[] value) {
            if (MESSAGE_CHAR_UUID.equals(characteristic.getUuid())) {
                String receivedMessage = new String(value, StandardCharsets.UTF_8);
                if (messageListener != null) messageListener.onMessageReceived(device.getAddress(), receivedMessage);
            }
            if (responseNeeded && gattServer != null) {
                gattServer.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value);
            }
        }
    };

    public void connectAndSend(String address, String message) {
        if (!hasPermissions() || bluetoothAdapter == null) return;
        BluetoothDevice device;
        try { device = bluetoothAdapter.getRemoteDevice(address); } catch (Exception e) { return; }

        if (bluetoothGatt != null) bluetoothGatt.close();
        pendingMessage = message;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            bluetoothGatt = device.connectGatt(context, false, gattClientCallback, BluetoothDevice.TRANSPORT_LE);
        } else {
            bluetoothGatt = device.connectGatt(context, false, gattClientCallback);
        }
    }

    private BluetoothGattCallback gattClientCallback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) gatt.discoverServices();
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            if (status == BluetoothGatt.GATT_SUCCESS && pendingMessage != null) {
                BluetoothGattService service = gatt.getService(SERVICE_UUID);
                if (service != null) {
                    BluetoothGattCharacteristic charac = service.getCharacteristic(MESSAGE_CHAR_UUID);
                    if (charac != null) {
                        byte[] val = pendingMessage.getBytes(StandardCharsets.UTF_8);
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeCharacteristic(charac, val, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
                        } else {
                            charac.setValue(val);
                            gatt.writeCharacteristic(charac);
                        }
                        pendingMessage = null;
                    }
                }
            }
        }
    };

    public void stopServer() {
        try {
            if (advertiser != null) advertiser.stopAdvertising(advertiseCallback);
            if (gattServer != null) gattServer.close();
            if (bluetoothGatt != null) bluetoothGatt.close();
        } catch (Exception e) {}
    }
}
