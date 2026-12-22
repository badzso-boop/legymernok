<!-- Forrás: https://h5p.org/documentation/setup/drupal7 · letöltve: 2026-12-01 -->

# Set up H5P for Drupal 7

## You are here

H5P Guides 

# Set up H5P for Drupal 7

## Download and install Drupal

Skip this step if you already have a running Drupal 7 installation.

- Download [Drupal 7](https://drupal.org/node/3060/release?api_version%5B%5D=103) from drupal.org.
- Follow the usual [installation instructions
](https://drupal.org/documentation/install)

## Install the H5P module

1. Find the latest H5P module from [the H5P project page](https://drupal.org/project/h5p) on drupal.org.

## [Download H5P modul from drupal.org](/file/191786)

 ![Download H5P modul from drupal.org](https://h5p.org/sites/default/files/Download-H5P-module-from-drupal.org_.png)  

2. Install the H5P module as you usually install a Drupal module. If you are new to Drupal modules, you can take a look at Drupal's [installing modules guide](https://www.drupal.org/documentation/install/modules-themes/modules-7).

## [Drupal - add new module](/file/191832)

 ![Drupal - add new module](https://h5p.org/sites/default/files/drupal-add-new-module.png)  
3. Navigate to your site's module administration pages (/admin/modules/). Scroll to the section named "Other" and enable the "H5P" and "H5P Editor" modules.

## 

## [Enable H5P module Drupal](/file/191795)

 ![Enable H5P module Drupal](https://h5p.org/sites/default/files/Enable-H5P-module_0.png)  

## Install content types

Now your module is set up, and you can start creating H5P Content. After you click on "Add new" The H5P Hub will load - offering you a variety of content types to pick from. 
Below you can see how to get new content types from the H5P Hub. 

Here you can find [Tutorials](https://h5p.org/documentation/for-authors/tutorials) how to create content using different content types.

## Roles and permissions

Depending on the framework used, access to H5P features may be controlled by defining the permissions for roles or users.

In Drupal, H5P has the following permissions available. They should be assigned users/roles as shown.

|   | content writer | site editor | site administrator | 
| create h5p | Yes | Yes | Yes | 
| edit own h5p | Yes | Yes | Yes | 
| delete own h5p | Yes | Yes | Yes | 
| edit any h5p | No | Yes | Yes | 
| delete any h5p | No | Yes | Yes | 
| update h5p libraries | No | Maybe* | Yes | 
| access all H5P results | No | Yes | Yes | 
| Access own H5P results | Yes | Yes | Yes | 
| Access h5p results for own content | Yes | Yes | Yes | 
| Create restricted H5P content types | Maybe** | Maybe** | Yes | 

* The "update h5p libraries" permissions enables the user to upload H5Ps with updated library versions. Whether or not editors should have this access is up to site policy.

Updating old content to new versions can change their appearance and functionality significantly, preserving old content through library upgrades is always one of the main focuses of a library developer. Be aware of possible versioning and content upgrades issues when letting users upload altered H5P libraries.

** The "Create restricted H5P content types" permissions enables the user to create content types that users without this permission aren't allowed to create. Admins can configure what content types are restricted at admin/content/h5p. Who should have this access is up to the site policy.

## []Enable H5P shortcodes

The H5P module for Drupal includes an input filter allowing authors to insert shortcodes like this:

## [Selection_081.png](/file/7971)

 ![](https://h5p.org/sites/default/files/Selection_081.png)  

where 123 is the node id. To use these shortcodes this filter must be enabled:

1. Go to admin/config/content/formats
2. Click on configure for the textformat you want to enable H5P shortcodes for
3. Enable the "H5P Content" filter, and make sure it is last in the list of enabled filters
4. Click "Save configuration"

By doing this the H5P shortcodes should be possible to use for all authors who have access to this text format. Do note that the H5P filter disables caching for text formats using it. With page caching or similar turned on this shouldn't be noticeable.

## []Enable result reports

By enabling Drupal's [Views module](https://www.drupal.org/project/views) a view will appear as a tab on each H5P node and on each user profile displaying basic result data.

## []Compatibility problems with httprl module 

Users have reported problems enabling the H5P HUB on sites using the [httprl](https://www.drupal.org/project/httprl) module. More info [here](https://www.drupal.org/node/2878087).

