package com.rxcom.demo.properties;

import com.rx.cs.common.config.PDXCSProperties;
import com.rx.cs.common.config.ReloadListener;

/**
 * Singleton that manages pdx-cs.properties values specific to pdx_cs_security.
 */
public class PDXCSSecurityProperties {

    private static volatile PDXCSSecurityProperties _instance;
    private static Object creationLock = new Object();

    private PDXCSProperties properties;

    public static PDXCSSecurityProperties getInstance() {
        if( _instance == null ) {
            create();
        }
        return _instance;
    }

    static void create() {
        synchronized( creationLock ) {
            if( _instance == null ) {
                _instance = new PDXCSSecurityProperties();
            }
        }
    }

    static void clear() {
        synchronized( creationLock ) {
            PDXCSProperties.clear();
            _instance = null;
        }
    }

    public PDXCSSecurityProperties() {
        properties = PDXCSProperties.getInstance();
        properties.addReloadListener( new ReloadListener() {
            @Override
            public void reloaded() {
                ARSServiceProxy.initialize();
            }
        });
    }

    public int getPropertyInt( String key , int defaultValue ) {
        try {
            Integer returnInt = Integer.parseInt(getProperty(key));
            return returnInt.intValue();
        }
        catch( Throwable t ) {
            return defaultValue;
        }
    }

    public String getProperty( String key , String defaultValue ) {
        return properties.getProperties().getStringProperty(key,defaultValue);
    }

    public String getProperty( String key ) {
        return properties.getProperty(key);
    }

    public String[] getStringArrayProperty( String key , String[] defaultValue ) {
        return properties.getProperties().getStringArrayProperty(key,defaultValue);
    }

    public String[] getStringArrayProperty( String key ) {
        return properties.getProperties().getStringArrayProperty(key);
    }

    public boolean reload() {
        return properties.reload();
    }
}
