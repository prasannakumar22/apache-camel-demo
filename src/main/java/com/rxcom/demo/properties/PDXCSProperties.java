package com.rxcom.demo.properties;

import java.util.ArrayList;
import java.util.List;
import java.util.StringTokenizer;

import org.apache.commons.configuration.PropertiesConfiguration;
import org.apache.commons.configuration.reloading.FileChangedReloadingStrategy;
import org.apache.commons.configuration.reloading.ReloadingStrategy;
import org.apache.commons.lang.ArrayUtils;

/**
 * Access to pdx-cs.properties files and Mongo DB config properties.
 *
 * @author bhelm
 */
public class PDXCSProperties implements Reloadable {
    //private static Log log = LogFactory.getLog(PDXCSProperties.class);

    public static final String MONGO_CONFIG_NAME = "pdx-cs";
    public static final String PDX_CS_PROPERTIES_FILE_NAME = MONGO_CONFIG_NAME + ".properties";
    public static final String PROPERTY_NAME_BASE = "com.rx.cs.";
    public static final String FILE_OVERRIDE_PROPERTY_NAME = PROPERTY_NAME_BASE + "pdx.configuration.location";
    public static final String CONFIG_LOCATION_PROPERTY_NAME = PROPERTY_NAME_BASE + "configuration.location";

    private static volatile PDXCSProperties _instance;
    private static Object creationLock = new Object();

    /**
     * Singleton accessor, creates instance and
     * loads properties on first access.
     *
     * @return only PDXCSProperties instance
     */
    public static PDXCSProperties getInstance() {
        if( _instance == null ) {
            synchronized( creationLock ) {
                if( _instance == null ) {
                    _instance = new PDXCSProperties();
                    ReloadManager.getInstance().registerReloadable(_instance);
                }
            }
        }
        return _instance;
    }

    /**
     * Clear the singleton instance (will be recreated
     * on subsequent access via lazy initialization)
     */
    public static void clear() {
        synchronized( creationLock ) {
            ReloadManager.getInstance().removeReloadable(_instance);
            _instance = null;
        }
    }

    private ReloadableProperties properties;

    private List<ReloadListener> reloadListeners = new ArrayList<ReloadListener>();

    /**
     * Allow a Listener to know when we check properties for reload.
     *
     * @param rl ReloadListener to notify when reload() is called.
     */
    public void addReloadListener( ReloadListener rl ) {
        reloadListeners.add(rl);
    }

    /**
     * Remove a Listener previously added.
     *
     * @param rl ReloadListener to no longer notify when reload() is called.
     * @return true if listener was found and removed, false if not found
     */
    public boolean removeReloadListener( ReloadListener rl ) {
        return reloadListeners.remove(rl);
    }

    // Singleton pattern, private constructor, see getInstance()
    private PDXCSProperties() {
        initializeProperties();
    }

    /**
     * Use a SearchParameterBuilder to build a SearchPathParameter
     * list for the ReloadableProprties file pdx-cs.properties.
     */
    protected void initializeProperties() {
        List<SearchPathParameter> searchPath = new SearchParameterBuilder()
                .addFileOverride( FILE_OVERRIDE_PROPERTY_NAME )
                .addSystemProperty( CONFIG_LOCATION_PROPERTY_NAME )
                .addWSO2Conf()
                .addTomcatConf()
                .addWeblogicDomainHome()
                .addSystemProperty("user.dir")
                .addSearchPathParameter( SearchPath.CLASS, getClass().getName() )
                .addSystemResource()
                .addMongoConfig( MONGO_CONFIG_NAME )
                .toList();
        properties = ReloadableProperties.create( PDX_CS_PROPERTIES_FILE_NAME, searchPath );
    }

    /**
     * Convenience method to get String property
     * value from ReloadableProperties instance.
     *
     * @param propertyName
     * @return property value for given name
     */
    public String getProperty( String propertyName ) {
        return getProperties().getStringProperty( propertyName );
    }

    /**
     * Tell our ReloadableProperties instance to reload itself if needed.
     * Implements Reloadable interface.
     *
     * @return true if resource was reloaded, false if no reload was needed
     */
    @Override
    public boolean reload() {
        if( properties != null ) {
            if( properties.reload() ) {
                notifyReloadListeners();
                return true;
            }
        }
        return false;
    }

    private void notifyReloadListeners() {
        for( ReloadListener rl : reloadListeners ) {
            rl.reloaded();
        }
    }

    /**
     * Accessor for our ReloadableProperties instance
     *
     * @return ReloadableProperties instance
     */
    public ReloadableProperties getProperties() {
        return properties;
    }

    /**
     * If we are configured with a PropertiesConfiguration,
     * get the refresh delay value from the ReloadingStrategy.
     *
     * @return refresh delay or -1 if not configured
     */
    public long getReloadingStrategyRefreshDelay() {
        PropertiesConfiguration fileConfig = properties == null ? null : properties.findPropertiesFileConfig();
        if( fileConfig != null ) {
            ReloadingStrategy rs = fileConfig.getReloadingStrategy();
            if( rs != null && rs instanceof FileChangedReloadingStrategy ) {
                FileChangedReloadingStrategy frs = (FileChangedReloadingStrategy) rs;
                return frs.getRefreshDelay();
            }
        }
        return -1;
    }

    /**
     * If we are configured with a PropertiesConfiguration,
     * set the refresh delay value in the ReloadingStrategy.
     * This allows setting low values for speedier tests.
     *
     * @param refreshDelayMs refresh delay in milliseconds
     */
    public void setReloadingStrategyRefreshDelay( long refreshDelayMs ) {
        properties.setReloadingStrategyRefreshDelay( refreshDelayMs );
    }

    /**
     * Utility method to build a display String for a
     * String array that does not include the outer brackets.
     *
     * @param values String array to convert to a display String
     * @return display String for given String array with no outer brackets
     */
    public static String arrayToString( String[] values ) {
        String value = values == null || values.length == 0 ? "" : values[0];
        if( values != null && values.length > 1 ) {
            value = ArrayUtils.toString(values);
            value = value.substring(1, value.length()-1); // strip off { and }
        }
        return value;
    }

    /**
     * Utility method to parse a comma-delimited
     * display String into a String array.
     *
     * @param values String to convert to a String array
     * @return String array parsed from given String
     */
    public static String[] stringToArray( String values ) {
        if( values == null ) {
            return new String[0];
        }
        StringTokenizer st = new StringTokenizer( values, ", ");
        String[] array = new String[st.countTokens()];
        for( int i = 0; i < array.length; i++ ) {
            array[i] = st.nextToken();
        }
        return array;
    }
}
