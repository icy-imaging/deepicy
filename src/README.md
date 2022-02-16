# Source Code Organization

DeepIcy is organized in two main packages:

- *plugins/danyfel80/deepicy/tf1*: Holds the plugin needed to be executed from Icy (entry point). When launched, it creates the UI located in the *org/bioimageanalysis/icy/deepicy/ui* package.

- *org/bioimageanalysis/icy/deepicy*: Holds all the core functionalities of the project.
  - *model*: Holds the execution logic for the plugin.
  - *tools*: Utilitary classes are stored in this package.
  - *ui*: All code related to graphic interaction with the user is stored here. Mostly graphic components and their controllers.