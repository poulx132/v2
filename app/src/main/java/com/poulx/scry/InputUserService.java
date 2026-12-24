package com.poulx.scry;

import android.os.RemoteException;
import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Berjalan lewat Shizuku (hak shell/root). Membaca /dev/input tanpa mengambil alih,
 * jadi game tetap menerima input. Hanya tombol yang ada di overlay yang diteruskan.
 */
public class InputUserService extends IInputService.Stub {
    private volatile IInputCallback callback;
    private volatile boolean started;
    private final Set<String> open = ConcurrentHashMap.newKeySet();

    private final Set<String> reading = ConcurrentHashMap.newKeySet();

    public InputUserService() { }

    @Override
    public int devices() { return reading.size(); }

    @Override
    public synchronized void start(IInputCallback cb) {
        callback = cb;
        if (started) return;
        started = true;
        new Thread(() -> {
            while (true) {
                File[] files = new File("/dev/input").listFiles();
                if (files != null) for (File f : files) {
                    if (f.getName().startsWith("event") && open.add(f.getPath())) {
                        new Thread(() -> read(f.getPath())).start();
                    }
                }
                try { Thread.sleep(2000); } catch (InterruptedException e) { return; }
            }
        }).start();
    }

    private void read(String path) {
        // struct input_event: 24 byte (64-bit) atau 16 byte (32-bit)
        int size = android.os.Process.is64Bit() ? 24 : 16;
        byte[] buf = new byte[size * 64];
        try (FileInputStream in = new FileInputStream(path)) {
            reading.add(path);
            int n;
            while ((n = in.read(buf)) > 0) {
                ByteBuffer bb = ByteBuffer.wrap(buf, 0, n).order(ByteOrder.nativeOrder());
                for (int off = 0; off + size <= n; off += size) {
                    int type = bb.getShort(off + size - 8) & 0xffff;
                    int code = bb.getShort(off + size - 6) & 0xffff;
                    int value = bb.getInt(off + size - 4);
                    boolean key = type == 1 && value != 2 && Keys.isShown(Keys.normalize(code));
                    boolean wheel = type == 2 && code == 8;
                    if ((key || wheel) && callback != null) {
                        try { callback.onInput(type, code, value); }
                        catch (RemoteException e) { System.exit(0); }
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            open.remove(path);
            reading.remove(path);
        }
    }

    @Override
    public void destroy() { System.exit(0); }
}
