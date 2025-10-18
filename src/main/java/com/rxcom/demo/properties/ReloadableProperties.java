package com.rxcom.demo.properties;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.apache.commons.configuration.AbstractFileConfiguration;
import org.apache.commons.configuration.CompositeConfiguration;
import org.apache.commons.configuration.Configuration;
import org.apache.commons.configuration.ConversionException;
import org.apache.commons.configuration.PropertiesConfiguration;
import org.apache.commons.configuration.event.ConfigurationErrorEvent;
import org.apache.commons.configuration.event.ConfigurationErrorListener;
import org.apache.commons.configuration.event.ConfigurationListener;
import org.apache.commons.configuration.event.EventSource;
import org.apache.commons.configuration.reloading.FileChangedReloadingStrategy;
import org.apache.commons.configuration.reloading.ReloadingStrategy;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import com.pdxinc.sec.DecryptionService;
import com.pdxinc.sec.EnterpriseEncryptionFactory;
import com.rx.cs.common.mongo.MongoClientManager;
import com.rx.cs.common.mongo.PropertiesMongoConfiguration;

/**
 * Handles loading and reloading of property files, also supports the concept of override files if needed
 * A MongoDB default configuration database is also supported if a MONGO_CONFIG SearchPath is included
 * in the main search path (not the override search path). In that case, Mongo host/port list, user, and
 * password properties are required.
 *
 * @author wfuller
 */
public final class ReloadableProperties extends AbstractReloadableResource implements ConfigurationErrorListener {

    private static final Log LOG = LogFactory.getLog( ReloadableProperties.class );
    static final char[] PROPERTY_DECRYPTION_KEY = new char[] {'q','1','&','u','Z','W','%','c','e','j','T','d','u','r','F','J'};

    private CompositeConfiguration configuration;

    private String fileName;
    private List<SearchPathParameter> searchPath;
    private ReloadingStrategy reloadingStrategy;

    // Support for override files
    private String overrideFileName;
    private List<SearchPathParameter> overrideSearchPath;
    private ReloadingStrategy overrideReloadingStrategy;

    // support for MongoDB
    private String mongoDbConfigurationName;

    private volatile boolean valid = true;

    /**
     * Factory method - create a ReloadableProperties instance for the given file name and search path.
     *
     * @param fileName Name of properties file to find
     * @param searchPath SearchPathParameter list telling where to look for properties file
     * @return newly created ReloadableProperties instance
     */
    public static ReloadableProperties create( String fileName, List<SearchPathParameter> searchPath ) {
        ReloadableProperties properties = new ReloadableProperties( fileName, searchPath );
        try {
            properties.init();
        } catch (ConfigurationException e) {
            LOG.error("Properties Configuration Error for " + fileName, e );
        }
        return properties;
    }

    /**
     * Factory method - create a ReloadableProperties instance for the given
     * file name, search path, and override file name and search path.
     *
     * @param fileName Name of properties file to find
     * @param searchPath SearchPathParameter list telling where to look for properties file
     * @param overrideFileName Name of properties file to find
     * @param overrideSearchPath SearchPathParameter list telling where to look for properties file
     * @return newly created ReloadableProperties instance
     */
    public static ReloadableProperties create( String fileName, List<SearchPathParameter> searchPath,
            String overrideFileName, List<SearchPathParameter> overrideSearchPath )
    {
        ReloadableProperties properties
                = new ReloadableProperties( fileName, searchPath, overrideFileName, overrideSearchPath );
        try {
            properties.init();
        } catch (ConfigurationException e) {
            LOG.error(String.format(
                    "Properties Configuration Error for %s with override %s", fileName, overrideFileName), e );
        }
        return properties;
    }

    /**
     * Construct a ReloadableProperties instance with no search path.
     * Call setSearchPath to set the search path before calling init().
     *
     * @param fileName Name of properties file to look for once search path is set
     */
    public ReloadableProperties( String fileName ) {
        this.fileName = fileName;
    }

    /**
     * Construct a ReloadableProperties instance with an override file name, but no search path.
     * Call setSearchPath and setOverrideSearchPath to set search paths before calling init().
     *
     * @param fileName Name of properties file to look for once search path is set
     * @param overrideFileName Name of properties file to look for once override search path is set
     */
    public ReloadableProperties( String fileName, String overrideFileName ) {
        this.fileName = fileName;
        this.overrideFileName = overrideFileName;
    }

    /**
     * Construct a ReloadableProperties instance with the given search path, but no override file.
     * Call init() to resolve the file on the path.
     *
     * @param fileName Name of properties file to look for once search path is set
     * @param searchPath SearchPathParameter list telling where to look for properties file
     */
    public ReloadableProperties( String fileName, List<SearchPathParameter> searchPath ) {
        this.fileName = fileName;
        this.searchPath = searchPath;
    }

    /**
     * Construct a ReloadableProperties instance for the given
     * file name, search path, and override file name and search path.
     * Call init() to resolve the files on the paths.
     *
     * @param fileName Name of properties file to find
     * @param searchPath SearchPathParameter list telling where to look for properties file
     * @param overrideFileName Name of properties file to find
     * @param overrideSearchPath SearchPathParameter list telling where to look for properties file
     */
    public ReloadableProperties( String fileName, List<SearchPathParameter> searchPath,
            String overrideFileName, List<SearchPathParameter> overrideSearchPath )
    {
        this.fileName = fileName;
        this.searchPath = searchPath;
        this.overrideFileName = overrideFileName;
        this.overrideSearchPath = overrideSearchPath;
    }

    /**
     * Construct a ReloadableProperties instance with
     * the given search path, but no override file.
     * Use the given RelaodingStrategy if given.
     * Call init() to resolve the file on the path.
     *
     * @param fileName Name of properties file to look for once search path is set
     * @param searchPath SearchPathParameter list telling where to look for properties file
     * @param reloadingStrategy ReloadingStrategy to use for the PropertyFileConfigurations
     *                          managed by this ReloadableProperties instance
     */
    public ReloadableProperties( String fileName, List<SearchPathParameter> searchPath, ReloadingStrategy reloadingStrategy ) {
        this.fileName = fileName;
        this.searchPath = searchPath;
        this.reloadingStrategy = reloadingStrategy;
    }

    /**
     * Construct a ReloadableProperties instance for the given
     * file name, search path, and override file name and search path.
     * Call init() to resolve the files on the paths.
     *
     * @param fileName Name of properties file to find
     * @param searchPath SearchPathParameter list telling where to look for properties file
     * @param reloadingStrategy RelaodingStrategy to use for the PropertyFileConfigurations
     *                          managed by this ReloadableProperties instance
     * @param overrideFileName Name of properties file to find
     * @param overrideSearchPath SearchPathParameter list telling where to look for properties file
     * @param overrideReloadingStrategy ReloadingStrategy to use for the PropertyFileConfigurations
     *                                  managed by this ReloadableProperties instance
     */
    public ReloadableProperties( String fileName, List<SearchPathParameter> searchPath, ReloadingStrategy reloadingStrategy,
            String overrideFileName, List<SearchPathParameter> overrideSearchPath, ReloadingStrategy overrideReloadingStrategy )
    {
        this.fileName = fileName;
        this.searchPath = searchPath;
        this.reloadingStrategy = reloadingStrategy;
        this.overrideFileName = overrideFileName;
        this.overrideSearchPath = overrideSearchPath;
        this.overrideReloadingStrategy = overrideReloadingStrategy;
    }

    /**
     * Initialize the reloadable resource
     *
     * @throws ConfigurationException if configuraiton creation or initialization fails
     */
    @Override
    public void init() throws ConfigurationException {
        CompositeConfiguration oldCompositeConfiguration = this.configuration;
        CompositeConfiguration newCompositeConfiguration = null;

        Configuration newConfiguration = ConfigurationFactory.createPropertiesConfiguration( fileName, searchPath, reloadingStrategy );
        Configuration newOverrideConfiguration = ConfigurationFactory.createPropertiesConfiguration( overrideFileName, overrideSearchPath, overrideReloadingStrategy );

        if ( newConfiguration != null || newOverrideConfiguration != null ) {
            newCompositeConfiguration = new CompositeConfiguration();

            // Override file goes first
            if ( newOverrideConfiguration != null ) {
                newCompositeConfiguration.addConfiguration( newOverrideConfiguration );
            }

            if ( newConfiguration != null ) {
                newCompositeConfiguration.addConfiguration( newConfiguration );
            }

            newCompositeConfiguration.addErrorListener( this );
            configuration = newCompositeConfiguration;

            // Clean up old configuration
            if ( oldCompositeConfiguration != null ) {
                oldCompositeConfiguration.clearErrorListeners();
                oldCompositeConfiguration.clear();
                oldCompositeConfiguration = null;
            }

            initMongoConfig();

            valid = getConfigurationCount() > 0;
            if( ! valid ) {
                if( overrideFileName != null ) {
                    LOG.error(String.format("No valid configurations for files %s or %s.", fileName, overrideFileName ));
                } else {
                    LOG.error(String.format("No valid configuration found for file %s.", fileName));
                }
            }
        } else {
            valid = false;
        }
    }

    private void initMongoConfig() {
        findOrAddPropertiesMongoConfiguration();
    }

    /**
     * If there is a no Mongo configuration associated with this ReloadableProperties, add one.
     *
     * @return PropertiesMongoConfiguration if added or existing, null if not configured
     */
    public PropertiesMongoConfiguration findOrAddPropertiesMongoConfiguration() {
        PropertiesMongoConfiguration mongoPropertiesConfig = findMongoConfig();
        if( mongoPropertiesConfig == null ) {
            PropertiesMongoConfiguration newMongoConfig = checkMongoConfig();
            if( newMongoConfig != null ) {
                configuration.addConfiguration( newMongoConfig );
                mongoPropertiesConfig = newMongoConfig;
            }
        }
        return mongoPropertiesConfig;
    }

    /**
     * Do we want to reload properties from Mongo every time a reload check happens, or never?
     * A PropertiesMongoConfiguration has no file timestamp to check for updates, so we have
     * no choice but to either read from the database every time, else only the first time
     * with no reload. Default is false, never reload, which means edited properties do not
     * take effect until application restart.
     *
     * @return true to reload properties from Mongo often, false to never reload them.
     */
    public boolean isMongoReloadSupported() {
        return Boolean.TRUE.equals(getBooleanProperty(PropertiesMongoConfiguration.MONGO_DB_RELOAD_PROPERTY));
    }

    /**
     * Get the value of the db.mongo.host property. Convenience method.
     *
     * @return Mongo hosts address list
     */
    public String[] getMongoHosts() {
        return getStringArrayProperty(PropertiesMongoConfiguration.MONGO_DB_HOSTS_PROPERTY);
    }

    private PropertiesMongoConfiguration checkMongoConfig() {
        if( ! checkMongoEnabledProperty() ) {
            LOG.debug("Mongo not enabled for configuration properties, set com.rx.cs.mongo.config.enabled=true to enable it.");
            return null;
        }
        boolean hasConfigNameProperty = checkConfigNameProperty();
        boolean hasMongoConfigSearchParam = checkMongoConfigSearchParam();
        if( hasConfigNameProperty || hasMongoConfigSearchParam ) {
            boolean usePdxCsDefaults = ! PDXCSProperties.PDX_CS_PROPERTIES_FILE_NAME.equals( fileName );
            PropertiesMongoConfiguration config = MongoClientManager
                    .createPropertiesMongoConfiguration( getMongoDbConfigurationName(),
                            this, usePdxCsDefaults );
            if( config != null ) {
                return config;
            }
        }
        LOG.debug("No Mongo configuration specified.");
        return null;
    }

    /**
     * Is the Mongo config.enabled property set for this instance?
     *
     * @return true if property is set to true, false if not set or not set to true
     */
    public boolean checkMongoEnabledProperty() {
        // see if configuration name property is set in previous config
        String nameProp = PropertiesMongoConfiguration.MONGO_PROPERTIES_BASE_NAME + "config.enabled";
        return Boolean.TRUE.equals( getBooleanProperty( nameProp ) );
    }

    private boolean checkMongoConfigSearchParam() {
        if( searchPath != null ) {
            for( SearchPathParameter pathParam : searchPath ) {
                if( pathParam.getSearchPath().equals(SearchPath.MONGO_CONFIG) ) {
                    Object configNameFromSearchPath = pathParam.getSearchValue();
                    if( configNameFromSearchPath != null ) {
                        setMongoDbConfigurationName( configNameFromSearchPath.toString() );
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean checkConfigNameProperty() {
        // see if configuration name property is set in previous config
        String nameProp = PropertiesMongoConfiguration.MONGO_PROPERTIES_BASE_NAME + "config.name";
        String configNamePropVal = getStringProperty( nameProp );
        if( configNamePropVal != null && ! configNamePropVal.isEmpty() ) {
            setMongoDbConfigurationName( configNamePropVal );
            return true;
        }
        return false;
    }

    /**
     * Reloads the resource with current configuration if needed
     *
     * @return true if resource was reloaded, false if no reload was needed
     */
    @Override
    public boolean reload() {
        if ( isConfigured() ) {
            for ( int i = 0; i < this.configuration.getNumberOfConfigurations(); i++ ) {
                Configuration tempConfig = this.configuration.getConfiguration( i );
                // Only reload AbstractFileConfiguration
                if ( tempConfig instanceof AbstractFileConfiguration ) {
                    AbstractFileConfiguration fileConfig = (AbstractFileConfiguration)tempConfig;
                    if( fileConfig.getReloadingStrategy().reloadingRequired() ) {
                        fileConfig.reload();
                        return true;
                    }
                }
            }
        } else {
            try {
                init();
                return true; // initial load counts as reload
            } catch ( ConfigurationException e ) {
                configuration = null;
                LOG.warn( "Unable to configure property file", e );
            }
        }
        return false;
    }

    /**
     * Refreshes the resource with new configuration
     */
    @Override
    public void refresh() throws ConfigurationException {
        this.valid = false;
        super.refresh();
    }

    private boolean isConfigured( String key ) {
        return isConfigured() && key != null && configuration.containsKey( key );
    }

    private boolean isConfigured() {
        return configuration != null && this.valid;
    }

    /**
     * Retrieves String property from property file based on key.
     * If not found, return the given default value.
     *
     * @param key Property name
     * @param defaultValue Value to return if property not set
     * @return a String value if key is found else the default value
     */
    public String getStringProperty( String key, String defaultValue ) {
        String value = defaultValue;

        if ( isConfigured( key ) ) {
            try {
                value = configuration.getString( key, defaultValue );
            } catch ( ConversionException e ) {
                LOG.warn( "Conversion to String error for key - " + key, e );
            }
        }

        return value;
    }

    /**
     * Retrieves String property from property file based on key.
     * If not found, return null.
     *
     * @param key Property name
     * @return a String value if key is found else null
     */
    public String getStringProperty( String key ) {
        return getStringProperty( key, null );
    }

    /**
     * Retrieves String Array property from property file based on key.
     * If not found, return the given default value.
     *
     * @param key Property name
     * @param defaultValue String Array valuer to return if property not set
     * @return a String Array value if key is found else the default value
     */
    public String[] getStringArrayProperty( String key, String[] defaultValue ) {
        String[] value = defaultValue;

        if ( isConfigured( key ) ) {
            try {
                value = configuration.getStringArray( key );
            } catch ( ConversionException e ) {
                LOG.warn( "Conversion to String Array error for key - " + key, e );
            }
        }

        return value;
    }

    /**
     * Retrieves String Array property from property file based on key.
     * If not found, return null.
     *
     * @param key Property name
     * @return a String Array value if key is found else null
     */
    public String[] getStringArrayProperty( String key ) {
        return getStringArrayProperty( key, null );
    }

    /**
     * Retrieves Double property from property file based on key
     * If not found, return the given default value.
     *
     * @param key Property name
     * @return a Double value if key is found else default value
     */
    public Double getDoubleProperty( String key, Double defaultValue ) {
        Double value = defaultValue;

        if ( isConfigured( key ) ) {
            try {
                value = configuration.getDouble( key, defaultValue );
            } catch ( ConversionException e ) {
                LOG.warn( "Conversion to Double error for key - " + key, e );
            }
        }

        return value;
    }

    /**
     * Retrieves Double property from property file based on key
     * If not found, return null.
     *
     * @param key Property name
     * @return a Double value if key is found else null
     */
    public Double getDoubleProperty( String key ) {
        return getDoubleProperty( key, null );
    }

    /**
     * Retrieves Integer property from property file based on key.
     * If not found, return the given default value.
     *
     * @param key Property name
     * @return an Integer value if key is found else default value
     */
    public Integer getIntegerProperty( String key, Integer defaultValue ) {
        Integer value = defaultValue;

        if ( isConfigured( key ) ) {
            try {
                value = configuration.getInteger( key, defaultValue );
            } catch ( ConversionException e ) {
                LOG.warn( "Conversion to Integer error for key - " + key, e );
            }
        }

        return value;
    }

    /**
     * Retrieves Integer property from property file based on key.
     * If not found, return null.
     *
     * @param key Property name
     * @return an Integer value if key is found else null
     */
    public Integer getIntegerProperty( String key ) {
        return this.getIntegerProperty( key, null );
    }

    /**
     * Retrieves Long property from property file based on key
     * If not found, return the given default value.
     *
     * @param key Property name
     * @return a Long value if key is found else default value
     */
    public Long getLongProperty( String key, Long defaultValue ) {
        Long value = defaultValue;

        if ( isConfigured( key ) ) {
            try {
                value = configuration.getLong( key, defaultValue );
            } catch ( ConversionException e ) {
                LOG.warn( "Conversion to Integer error for key - " + key, e );
            }
        }

        return value;
    }

    /**
     * Retrieves Long property from property file based on key
     * If not found, return null.
     *
     * @param key Property name
     * @return a Long value if key is found else null
     */
    public Long getLongProperty( String key ) {
        return this.getLongProperty( key, null );
    }

    /**
     * Retrieves Boolean property from property file based on key.
     * If not found, return the given default value.
     *
     * @param key Property name
     * @return a Boolean value if key is found else default value
     */
    public Boolean getBooleanProperty( String key, Boolean defaultValue ) {
        Boolean value = defaultValue;

        if ( isConfigured( key ) ) {
            try {
                value = configuration.getBoolean( key, defaultValue );
            } catch ( ConversionException e ) {
                LOG.warn( "Conversion to Boolean error for key - " + key, e );
            }
        }

        return value;
    }

    /**
     * Retrieves Boolean property from property file based on key.
     * If not found, return null.
     *
     * @param key Property name
     * @return a Boolean value if key is found else null
     */
    public Boolean getBooleanProperty( String key ) {
        return this.getBooleanProperty( key, null );
    }

    /**
     * Get an iterator across all keys in all contained configurations.
     *
     * @return iterator for all keys
     */
    public Iterator<String> getKeys() {
        return configuration == null ?
                new ArrayList<String>().iterator() : configuration.getKeys();
    }

    /**
     * WARNING: This does not write to internal property file
     *
     * @param key Property name
     * @param value Property value
     */
    public void setInMemoryProperty( String key, Object value ) {
        configuration.setProperty( key, value );
    }

    /**
     * Notifies this listener that in an observed configuration an error
     * occurred. All information available about this error, including the
     * causing {@code Throwable} object, can be obtained from the passed
     * in event object.
     *
     * @param event
     *         the event object with information about the error
     */
    @Override
    public void configurationError( ConfigurationErrorEvent event ) {
        if ( isConfigured() ) {
            // Only need to handle this if it is previously configured correctly
            // This will only occur when reload is called and for some reason file
            // was deleted or something like that
            this.valid = false;
            LOG.error( "Configuration error occurred", event.getCause() );
        }
    }

    /**
     * Adds a configuration listener to the configuration for this object.
     *
     * @param l the listener to add
     */
    public void addConfigurationListener( ConfigurationListener l ) {
        if( configuration != null ) {
            for ( int i = 0; i < this.configuration.getNumberOfConfigurations(); i++ ) {
                Configuration tempConfig = this.configuration.getConfiguration( i );
                if( tempConfig instanceof EventSource ) {
                    ((EventSource)tempConfig).addConfigurationListener(l);
                }
            }
        }
    }

    /**
     * Removes the specified event listener so that it does not receive any
     * further events caused by the configuration for this object.
     *
     * @param l the listener to be removed
     * @return a flag whether the event listener was found
     */
    public boolean removeConfigurationListener( ConfigurationListener l ) {
        boolean found = false;
        if( configuration != null ) {
            for ( int i = 0; i < this.configuration.getNumberOfConfigurations(); i++ ) {
                Configuration tempConfig = this.configuration.getConfiguration( i );
                if( tempConfig instanceof EventSource ) {
                    if( ((EventSource)tempConfig).removeConfigurationListener(l) ) {
                        found = true;
                    }
                }
            }
        }
        return found;
    }

    public void setFileName( String fileName ) {
        this.fileName = fileName;
    }

    public void setSearchPath( List<SearchPathParameter> searchPath ) {
        this.searchPath = searchPath;
    }

    public void setReloadingStrategy( ReloadingStrategy reloadingStrategy ) {
        this.reloadingStrategy = reloadingStrategy;
    }

    public void setOverrideFileName( String overrideFileName ) {
        this.overrideFileName = overrideFileName;
    }

    public void setOverrideSearchPath( List<SearchPathParameter> overrideSearchPath ) {
        this.overrideSearchPath = overrideSearchPath;
    }

    public void setOverrideReloadingStrategy( ReloadingStrategy overrideReloadingStrategy ) {
        this.overrideReloadingStrategy = overrideReloadingStrategy;
    }

    /**
     * Removes all property values but does not remove search paths, file names or reloading strategies for override
     * and default files.  Client must call init or reload to reinitialize property information.
     */
    public void clear() {
        this.configuration.clear();
        this.valid = false;
    }

    public String getMongoDbConfigurationName() {
        return mongoDbConfigurationName;
    }

    public void setMongoDbConfigurationName( String mongoDbConfigurationName ) {
        this.mongoDbConfigurationName = mongoDbConfigurationName;
    }

    /**
     * Get a decrypted value based on assuming the property value
     * associated with the given propertyName is encrypted using
     * the expected key for pdx-cs properties files. Return null
     * if the encrypted value is not found or cannot be decrypted.
     *
     * @param propertyName Name of property expecting to have an encrypted value
     * @return decrypted property value or null if not set or fails decryption
     */
    public String getDecryptedProperty( String propertyName ) {
        return getDecryptedProperty( propertyName, null );
    }

    /**
     * Get a decrypted value based on assuming the property value
     * associated with the given propertyName is encrypted using
     * the expected key for pdx-cs properties files. Return the
     * given default value if the encrypted value is not found
     * or cannot be decrypted.
     *
     * @param propertyName Name of property expecting to have an encrypted value
     * @param defaultValue Default value if encrypted value not set
     * @return decrypted property value or default if not set or fails decryption
     */
    public String getDecryptedProperty( String propertyName, String defaultValue ) {
        String decryptedValue = defaultValue;
        String encryptedValue = getStringProperty( propertyName );
        if( encryptedValue != null && ! encryptedValue.isEmpty() ) {
            try {
                DecryptionService decryptService = EnterpriseEncryptionFactory.getDecryptionService();
                decryptedValue = decryptService.decrypt( encryptedValue, new String(PROPERTY_DECRYPTION_KEY) );
            } catch (Exception e) {
                LOG.error("Property value for " + propertyName + " could not be decrypted: " + e.getMessage());
            }
        }
        return decryptedValue;
    }

    /**
     * Search the list of configurations for a PropertiesMongoConfiguration.
     * 
     * @return PropertiesMongoConfiguration instance or null if not found
     */
    public PropertiesMongoConfiguration findMongoConfig() {
        return (PropertiesMongoConfiguration)findConfig( PropertiesMongoConfiguration.class );
    }

    /**
     * Search the list of configurations for the first PropertiesConfiguration.
     * 
     * @return PropertiesConfiguration instance or null if not found
     */
    public PropertiesConfiguration findPropertiesFileConfig() {
        return (PropertiesConfiguration)findConfig( PropertiesConfiguration.class );
    }

    private Configuration findConfig( Class<? extends Configuration> configClass ) {
        if ( isConfigured() ) {
            for ( int i = 0; i < getConfigurationCount(); i++ ) {
                Configuration config = configuration.getConfiguration( i );
                if( configClass.isAssignableFrom(config.getClass()) ) {
                    return config;
                }
            }
        }
        return null;
    }

    /**
     * Get the properties file associated with the first PropertiesConfiguration.
     * Note that if there is an override file, it will be found rather than the
     * primary file, since the override configuration comes first.
     *
     * @return File name from PropertiesConfiguration
     */
    public String getFileName() {
        PropertiesConfiguration config = findPropertiesFileConfig();
        return config == null ? fileName : config.getFileName();
    }

    /**
     * Set the delay value in FileChangedReloadingStrategy in each PropertiesConfiguration.
     *
     * @param refreshDelayMs Refresh delay in milliseconds
     */
    void setReloadingStrategyRefreshDelay( long refreshDelayMs ) {
        for ( int i = 0; i < getConfigurationCount(); i++ ) {
            Configuration config = configuration.getConfiguration( i );
            if( config instanceof PropertiesConfiguration ) {
                PropertiesConfiguration fileConfig = (PropertiesConfiguration)config; 
                ReloadingStrategy rs = fileConfig.getReloadingStrategy();
                if( rs != null && rs instanceof FileChangedReloadingStrategy ) {
                    FileChangedReloadingStrategy frs = (FileChangedReloadingStrategy) rs;
                    frs.setRefreshDelay( refreshDelayMs );
                }
            }
        }
    }

    // for unit testing
    int getConfigurationCount() {
        return configuration == null ? 0 : configuration.getNumberOfConfigurations();
    }
}
