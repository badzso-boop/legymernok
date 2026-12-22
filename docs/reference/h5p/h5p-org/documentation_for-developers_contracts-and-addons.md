<!-- Forrás: https://h5p.org/documentation/for-developers/contracts-and-addons · letöltve: 2026-12-01 -->

# Contracts

## You are here

H5P Guides 

# Contracts

The H5P design is highly modular. Our composite H5Ps (e.g. [Course Presentation](/presentation), [Interactive Video](/interactive-video)) that contain integrated libraries communicate through a pattern called [Design by Contract (DbC)](https://en.wikipedia.org/wiki/Design_by_contract). The terminology comes from the relationship between a "client" and a "supplier" that defines a "contract" that the supplier must follow in order to satisfy the client. Similarly a library that wants to supply composite H5Ps must implement a set of contracts, more specifically accessible functions and variables. The composite H5P use these functions to get information from the integrated library.

Due to the lack of formal interfaces in javascript we document important contracts here:

- [Question type contract](/documentation/developers/contracts)

Navigation

 
- [Home](/) 
- [Examples & Downloads](/content-types-and-applications) 
- [Documentation](/documentation) 
- [Goals & Roadmap](/roadmap) 
- [Forum](/forum) 

Connect with H5P

 
- [Facebook](https://www.facebook.com/h5ptechnology) 
- [Twitter](https://www.twitter.com/h5ptechnology) 
- [GitHub](https://github.com/h5p) 
- [Contact Form](/contact) 
- [Newsletter](/newsletter) 

About

 
- H5P is an open source community driven project. [Join the Community](/getting-involved) and help us create richer online experiences! 
- [Project Licensing Information](/licensing) 
- [About the Project](/about-the-project) 

[H5P](/) 

 H5P is a registered [trademark](/trademark) of [H5P Group](https://h5p.group)
 [Privacy policy](/privacy) | Copyright © 2026 

 [Scroll to top]     

 [ ![Feedback](/sites/all/modules/feedback_simple/feedback_simple.png) ](/feedback/h5p-general/feedback)

