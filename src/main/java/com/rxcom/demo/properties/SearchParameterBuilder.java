package com.rxcom.demo.properties;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Helper class to handle creating the list of SearchPathParameter objects.
 * Follows the Builder pattern - methods return this instance for chaining.
 *
 * @author wfuller
 */
public class SearchParameterBuilder {

    private List<SearchPathParameter> searchPathParameters;

    public SearchParameterBuilder() {
        searchPathParameters = new ArrayList<SearchPathParameter>();
    }

    /**
     * Adds a SearchPathParameter object to the internal list.
     *
     * @param searchPath Type of search path parameter to create, one of SearchPath enum values
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addSearchPathParameter( SearchPath searchPath ) {
        return addSearchPathParameter( searchPath, null );
    }

    /**
     * Adds a SearchPathParameter object to the internal list if the searchValue is of the correct type.
     *
     * @param searchPath Type of search path parameter to create, one of SearchPath enum values
     * @param searchValue Parameter to pass to search path. What to pass varies by parameter type
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addSearchPathParameter( SearchPath searchPath, Object searchValue ) {
        if ( searchPath != null ) {
            if (searchPath.isCorrectClassType( searchValue ) ) {
                this.searchPathParameters.add( new SearchPathParameter( searchPath, searchValue ) );
            }
        }

        return this;
    }

    /**
     * Adds a SearchPathParameter object to the internal list if the searchValue is of the correct type.
     *
     * @param searchPath Type of search path parameter to create, one of SearchPath enum values
     * @param searchValue Parameter to pass to search path. What to pass varies by parameter type
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addSearchPathParameter( SearchPath searchPath, Object searchValue, Class<?> resourceClass ) {
        if ( searchPath != null ) {
            if (searchPath.isCorrectClassType( searchValue ) ) {
                this.searchPathParameters.add( new SearchPathParameter( searchPath, searchValue, resourceClass ) );
            }
        }

        return this;
    }

    /**
     * Adds a SearchPathParameter object to the internal list to find
     * a file in the given sub-directory if the sysProp exists.
     *
     * @param sysProp System property naming a file system path
     * @param subdirectory Sub-directory of system property path to search
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addSystemPropertySubdirectorySearchPathParameter( String sysProp, String subdirectory ) {
        String sysPropPath = System.getProperty( sysProp );
        if ( sysPropPath != null ) {
            addSearchPathParameter( SearchPath.PATH, String.format( "%s%s%s", sysPropPath, File.separator, subdirectory ) );
        }

        return this;
    }

    /**
     * Look in the conf subdirectory of carbon.home.
     *
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addWSO2Conf() {
        return addSystemPropertySubdirectorySearchPathParameter("carbon.home", "conf");
    }

    /**
     * Look in the conf subdirectory of catalina.home.
     *
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addTomcatConf() {
        return addSystemPropertySubdirectorySearchPathParameter("catalina.home", "conf");
    }

    /**
     * Look in the WebLogic DOMAIN_HOME, expected to be defined by a System property with that name.
     * You have to add that property, WebLogic does not define it for you.
     *
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addWeblogicDomainHome() {
        return addSearchPathParameter( SearchPath.SYSTEM_PROPERTY, "DOMAIN_HOME" );
    }

    /**
     * Look for a System resource not tied to a class/classloader.
     * 
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addSystemResource() {
        return addSearchPathParameter( SearchPath.SYSTEM_RESOURCE, null );
    }

    /**
     * Look for a System Property naming a location to search.
     * 
     * @param sysPropName System property specifying the directory to search
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addSystemProperty( String sysPropName ) {
        return addSearchPathParameter( SearchPath.SYSTEM_PROPERTY, sysPropName );
    }

    /**
     * Look for a System Property naming a resource to search.
     * 
     * @param sysPropName System property specifying the resource to search
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addSystemPropertyResource( String sysPropName ) {
        return addSearchPathParameter( SearchPath.SYSTEM_PROPERTY_RESOURCE, sysPropName );
    }

    /**
     * Look for a System Property naming a resource to search for using a class.
     * 
     * @param sysPropName System property specifying the resource to search
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addClassSystemPropertyResource( String sysPropName, Class<?> resourceClass ) {
        return addSearchPathParameter( SearchPath.CLASS_SYSTEM_PROPERTY_RESOURCE, sysPropName, resourceClass );
    }

    /**
     * Look in a MongoDB config document
     *
     * @param configName Name of document in MongoDB config DBCollection
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addMongoConfig( String configName ) {
        return addSearchPathParameter( SearchPath.MONGO_CONFIG, configName );
    }

    /**
     * Look for an absolute file path named by a System property.
     * Ignore the name passed to ReloadableProperties.
     *
     * @param sysPropName System property specifying the full path to a properties file
     * @return SearchParameterBuilder instance (Builder pattern)
     */
    public SearchParameterBuilder addFileOverride( String sysPropName ) {
        return addSearchPathParameter( SearchPath.SYSTEM_PROPERTY_FILE_OVERRIDE, sysPropName );
    }

    /**
     * Output of the builder pattern is a list and this should be the last method called.
     *
     * @return a copy of the internal list built instead of a reference to the internal list
     */
    public List<SearchPathParameter> toList() {
        return new ArrayList<SearchPathParameter>( searchPathParameters );
    }
}
